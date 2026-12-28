import FormCard from '../../../../shared/components/ui/FormCard';
import DetailTablePagination from '../../../../shared/components/ui/DetailTablePagination';
import { Pencil, Ban, Search, RotateCcw } from 'lucide-react';
import { useEffect, useRef, useState } from 'react';
import { readCurrentUser } from '../../../../auth/backendAuth';
import { withIdempotency } from '../../../../shared/services/mutationUtils';
import { changeSerial, serialBody, getHistory } from '../api/serialMaintenance';
import './SerialMaintenance.css';

export function SerialActions({ item, onRefresh, disabled }) {
  const dialog = useRef(null),
    attempt = useRef(null);
  const [mode, setMode] = useState(''),
    [error, setError] = useState(''),
    [busy, setBusy] = useState(false);
  const code = item.code ?? item.serial;
  const rename = mode === 'rename';
  if (readCurrentUser()?.vaiTro !== 'admin_toan_quyen' || item.status === 'DA_HUY') return null;
  function open(action) {
    if (attempt.current && action !== mode) {
      dialog.current.showModal();
      return;
    }
    setError('');

    setMode(action);
    dialog.current.showModal();
  }
  async function submit(e) {
    e.preventDefault();
    if (busy) return;
    const form = new FormData(e.currentTarget);
    setBusy(true);
    setError('');
    try {
      const body = serialBody(code, rename ? form.get('next') : null, form.get('reason'));
      await withIdempotency(attempt, 'serial:' + item.id + ':' + mode, body, (key, data) =>
        changeSerial(item.id, key, data)
      );
      dialog.current.close();

      onRefresh();
    } catch (err) {
      if ([404, 409, 403].includes(err.status)) {
        dialog.current.close();

        onRefresh(err.message);
      } else
        setError(
          err.message +
            (attempt.current ? ' Giữ nguyên dữ liệu để thử lại hoặc kiểm tra lịch sử.' : '')
        );
    } finally {
      setBusy(false);
    }
  }
  return (
    <div className="sm-actions">
      {[
        ['rename', 'Sửa mã', item.canRename, item.renameReason],
        ['cancel', 'Hủy mã', item.canCancel, item.cancelReason],
      ].map(([action, label, allowed, why]) => (
        <div key={action}>
          <button
            type="button"
            className={'sm-btn sm-' + action}
            title={!allowed ? why : label}
            disabled={disabled || busy || !allowed}
            onClick={() => open(action)}
          >
            {action === 'rename' ? <Pencil size={14} /> : <Ban size={14} />}
            {label}
          </button>
        </div>
      ))}
      {(!item.canRename || !item.canCancel) && (
        <details>
          <summary>Lý do khóa</summary>
          {[
            ...new Set(
              [
                !item.canRename && (item.renameReason || 'Chưa thể sửa mã'),
                !item.canCancel && (item.cancelReason || 'Chưa thể hủy mã'),
              ].filter(Boolean)
            ),
          ].map((reason) => (
            <small key={reason}>{reason}</small>
          ))}
        </details>
      )}
      <dialog
        className="sm-dialog"
        ref={dialog}
        aria-label={rename ? 'Sửa mã serial' : 'Hủy mã serial'}
        onCancel={(e) => {
          if (busy) e.preventDefault();
        }}
        onClose={() => {
          if (!attempt.current) setMode('');
        }}
      >
        {mode && (
          <form onSubmit={submit}>
            <h2>{rename ? 'Sửa mã serial' : 'Hủy mã serial'}</h2>
            <label>
              Mã hiện tại
              <input readOnly value={code} />
            </label>
            {rename ? (
              <label>
                Mã mới
                <input required name="next" maxLength={100} />
              </label>
            ) : (
              <p>
                Chỉ hủy mã dư. Mã này không thể sử dụng lại. Tồn kho, tiền đơn nhập và công nợ giữ
                nguyên.
              </p>
            )}
            <label>
              Lý do (bắt buộc)
              <input name="reason" required maxLength={150} />
            </label>
            {error && <p role="alert">{error}</p>}
            <footer>
              <button
                type="button"
                className="sm-btn"
                disabled={busy}
                onClick={() => dialog.current.close()}
              >
                Đóng
              </button>
              <button className={'sm-btn sm-' + mode} disabled={busy}>
                {busy ? 'Đang lưu…' : rename ? 'Lưu mã mới' : 'Xác nhận hủy mã'}
              </button>
            </footer>
          </form>
        )}
      </dialog>
    </div>
  );
}

export function SerialHistory({ orderId, serialId, revision }) {
  const [filters, updateFilters] = useState({ page: 0 }),
    [data, setData] = useState(null),
    [error, setError] = useState('');
  const admin = readCurrentUser()?.vaiTro === 'admin_toan_quyen';
  useEffect(() => {
    if (!admin) return;
    const ctrl = new AbortController();
    getHistory({ orderId, serialId }, filters, ctrl.signal)
      .then((result) => {
        if (!ctrl.signal.aborted) setData(result);
      })
      .catch((err) => {
        if (!ctrl.signal.aborted) setError(err.message);
      });
    return () => ctrl.abort();
  }, [admin, orderId, serialId, filters, revision]);
  if (!admin) return null;
  function setFilters(next) {
    setData(null);
    setError('');
    updateFilters(next);
  }
  const page = filters.page;
  return (
    <FormCard className="purchase-card sm-history" title="LỊCH SỬ SỬA VÀ HỦY SERIAL">
      <form
        onSubmit={(e) => {
          e.preventDefault();
          setFilters({ ...Object.fromEntries(new FormData(e.currentTarget)), page: 0 });
        }}
      >
        <input name="keyword" aria-label="Mã cũ hoặc mới" placeholder="Mã cũ hoặc mới" />
        <select name="hanh_dong" aria-label="Thao tác">
          <option value="">Mọi thao tác</option>
          <option value="SUA_MA">Sửa mã</option>
          <option value="HUY_MA">Hủy mã</option>
        </select>
        <input
          name="nguoi_thuc_hien_id"
          type="number"
          min="1"
          placeholder="ID người thực hiện"
          aria-label="ID người thực hiện"
        />
        <label>
          Từ <input name="tu_ngay" type="date" />
        </label>
        <label>
          Đến <input name="den_ngay" type="date" />
        </label>
        <button className="sm-btn sm-apply">
          <Search size={14} />
          Lọc
        </button>
        <button type="reset" className="sm-btn" onClick={() => setFilters({ page: 0 })}>
          <RotateCcw size={14} />
          Đặt lại
        </button>
      </form>
      {error ? (
        <p role="alert">
          {error}{' '}
          <button className="sm-btn" onClick={() => setFilters({ ...filters })}>
            Tải lại
          </button>
        </p>
      ) : !data ? (
        <p>Đang tải lịch sử…</p>
      ) : !data.items.length ? (
        <p>Chưa có thao tác phù hợp.</p>
      ) : (
        <div className="sm-scroll">
          <table>
            <thead>
              <tr>
                {['Thời gian', 'Nội dung', 'Phiên bản', 'Người thực hiện', 'Lý do'].map((h) => (
                  <th key={h}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {data.items.map((row) => (
                <tr key={row.id}>
                  <td>
                    {new Date(row.ngay_thuc_hien).toLocaleString('vi-VN', {
                      timeZone: 'Asia/Ho_Chi_Minh',
                    })}
                  </td>
                  <td>{row.noi_dung_thay_doi}</td>
                  <td>{row.ten_phien_ban}</td>
                  <td>
                    {row.ten_nguoi_thuc_hien} (#{row.nguoi_thuc_hien_id})
                  </td>
                  <td>{row.ly_do}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data?.pagination && (
        <DetailTablePagination
          idPrefix={'serial-history-' + (orderId || serialId)}
          totalItems={Number(data.pagination.total_elements)}
          currentPage={page + 1}
          pageSize={filters.limit || 20}
          onPageChange={(value) => setFilters({ ...filters, page: value - 1 })}
          onPageSizeChange={(value) => setFilters({ ...filters, limit: Number(value), page: 0 })}
        />
      )}
    </FormCard>
  );
}
