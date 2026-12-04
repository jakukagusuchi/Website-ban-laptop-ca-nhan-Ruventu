import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Check, ImageOff, Package, ReceiptText, ShieldCheck, Truck } from 'lucide-react';

import Header from '../components/Header';
import Footer from '../components/Footer';

import OrderModal from '../../features/orders/components/OrderModal';
import { isWaitingCodSettlement, label, money } from '../../features/orders/api/orderApi';

import { orderService } from '../../shared/services/orderService';
import {
  errorMessage,
  formatDateTimeVN,
  parseApiTime,
  withIdempotency,
} from '../../shared/services/mutationUtils';

import './OrderDetailPage.css';
import { customerOrderProgress } from './customerOrderProgress';

import {
  OrderLineAmount,
  OrderLineNotice,
  OrderPromotionSummary,
} from '../../shared/components/ui/OrderSaleDetails';
import SoldDevices from '../../shared/components/ui/SoldDevices';
import ComboContents from '../../shared/components/ui/ComboContents';
import { FormDropdown } from '../../shared/components/ui/FilterDropdown';

const returnLabels = {
  CHO_TIEP_NHAN: 'Chờ tiếp nhận',
  DA_NHAN_HANG: 'Đã nhận hàng',
  DA_HOAN_TIEN: 'Đã hoàn tiền',
};
const returnWindowMs = 7 * 24 * 60 * 60 * 1000;

export default function OrderDetailPage() {
  const { id } = useParams();

  const [order, setOrder] = useState(null);
  const [returns, setReturns] = useState(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState(null);
  const [loadAttempt, setLoadAttempt] = useState(0);
  const [error, setError] = useState('');
  const [returnsError, setReturnsError] = useState(false);
  const [busy, setBusy] = useState(false);
  const [dialog, setDialog] = useState(null);
  const [returnClock, setReturnClock] = useState(0);

  const busyRef = useRef(false);
  const cancelAttempt = useRef(null);

  const loadReturns = useCallback(
    async (signal) => {
      try {
        const response = await orderService.getReturns(
          {
            don_hang_id: Number(id),
            page: 0,
            limit: 100,
          },
          signal
        );

        if (signal?.aborted) return;

        setReturns(response.data.data?.items || []);
        setReturnsError(false);
      } catch {
        if (!signal?.aborted) {
          setReturnsError(true);
        }
      }
    },
    [id]
  );

  const load = useCallback(
    async (signal) => {
      try {
        const response = await orderService.getOrder(id, signal);

        if (signal?.aborted) return;

        setReturnClock(Date.now());
        const nextOrder = response.data.data;
        setOrder(nextOrder);
        setLoadError(null);
        if (nextOrder?.trang_thai_don_hang === 'HOAN_THANH') {
          void loadReturns(signal);
        }
      } catch (reason) {
        if (!signal?.aborted) {
          setLoadError({
            message: errorMessage(reason),
            status: reason.response?.status ?? reason.status,
          });
        }
      } finally {
        if (!signal?.aborted) setLoading(false);
      }
    },
    [id, loadReturns]
  );

  useEffect(() => {
    const controller = new AbortController();

    window.scrollTo(0, 0);
    setOrder(null);
    setLoading(true);
    setLoadError(null);
    setReturns(null);
    setReturnsError(false);
    setDialog(null);

    load(controller.signal);

    return () => controller.abort();
  }, [load, loadAttempt]);

  const run = async (request) => {
    if (busyRef.current) return;

    busyRef.current = true;
    setBusy(true);
    setError('');

    try {
      await request();
      setDialog(null);

      await load();
    } catch (reason) {
      setError(errorMessage(reason));
    } finally {
      busyRef.current = false;
      setBusy(false);
    }
  };

  const canCancel =
    order?.loai_don_hang === 'ONLINE' &&
    order?.trang_thai_xuat_kho === 'CHUA_XUAT_KHO' &&
    ['CHO_DUYET', 'CHO_HANG', 'CHO_THANH_TOAN', 'CHO_DONG_GOI'].includes(
      order?.trang_thai_don_hang
    );

  const completedAt = parseApiTime(order?.ngay_hoan_thanh)?.getTime() ?? NaN;
  const returnDeadline = completedAt + returnWindowMs;
  const canReturn =
    order?.trang_thai_don_hang === 'HOAN_THANH' &&
    order?.trang_thai_thanh_toan === 'DA_THANH_TOAN' &&
    order?.trang_thai_xuat_kho === 'DA_XUAT_KHO' &&
    completedAt <= returnClock &&
    returnClock < returnDeadline;

  useEffect(() => {
    if (!canReturn) return undefined;

    const timeout = window.setTimeout(
      () => setReturnClock(returnDeadline),
      Math.max(0, returnDeadline - Date.now())
    );
    return () => window.clearTimeout(timeout);
  }, [canReturn, returnDeadline]);

  const waitingCod = isWaitingCodSettlement(order);

  const updateDialog = (key, value) => setDialog((current) => ({ ...current, [key]: value }));

  const openReturn = () => {
    if (Date.now() >= returnDeadline) {
      setReturnClock(Date.now());
      return;
    }
    setError('');

    setDialog({
      type: 'return',
      reason: '',
      note: '',
      method: 'CHUYEN_KHOAN',
      quantities: Object.fromEntries(
        (order.san_pham || []).map((item) => [item.chi_tiet_don_hang_id, 0])
      ),
    });
  };

  const submitDialog = () => {
    if (dialog.type === 'cancel') {
      const body = cancelAttempt.current?.body || {
        ly_do: dialog.reason.trim(),
      };

      return run(() =>
        withIdempotency(cancelAttempt, `customer-cancel:${order.id}`, body, (key, frozenBody) =>
          orderService.cancelOrder(order.id, frozenBody.ly_do, key)
        )
      );
    }

    if (Date.now() >= returnDeadline) {
      setReturnClock(Date.now());
      return;
    }

    const lines = (order.san_pham || [])
      .map((item) => ({
        chi_tiet_don_hang_id: item.chi_tiet_don_hang_id,
        so_luong: Number(dialog.quantities[item.chi_tiet_don_hang_id] || 0),
      }))
      .filter((item) => item.so_luong > 0);

    if (!lines.length) return;

    return run(() =>
      orderService.requestReturn(order.id, {
        ly_do_tra: dialog.reason.trim(),
        hinh_thuc_hoan_tien: dialog.method,
        ghi_chu: dialog.note.trim() || null,
        chi_tiet_tra: lines,
      })
    );
  };

  const returnQuantityValid =
    dialog?.type !== 'return' ||
    ((order?.san_pham || []).some(
      (item) => Number(dialog.quantities[item.chi_tiet_don_hang_id]) > 0
    ) &&
      (order?.san_pham || []).every((item) => {
        const quantity = Number(dialog.quantities[item.chi_tiet_don_hang_id] || 0);

        return Number.isInteger(quantity) && quantity >= 0 && quantity <= Number(item.so_luong);
      }));

  return (
    <div className="order-detail-page">
      <Header />

      <main className="customer-order-main customer-order-container">
        <Link className="customer-order-back" to="/profile?tab=orders">
          <ArrowLeft size={16} aria-hidden="true" /> Đơn mua hàng
        </Link>
        <section className="customer-order-heading" aria-labelledby="customer-order-title">
          <div className="customer-order-heading-row">
            <div className="customer-order-heading-info">
              <h1 id="customer-order-title">
                Chi tiết đơn hàng {order && <span>#{order.ma_don_hang}</span>}
              </h1>
              {order && (
                <p className="customer-order-date">Ngày đặt {formatDateTimeVN(order.ngay_tao)}</p>
              )}
            </div>
            {order && (
              <span
                className="customer-order-status"
                data-status={waitingCod ? 'CHO_DOI_SOAT_COD' : order.trang_thai_don_hang}
              >
                {waitingCod ? 'ĐÃ NHẬN HÀNG — ĐANG HOÀN TẤT ĐƠN' : label(order.trang_thai_don_hang)}
              </span>
            )}
          </div>
          {order && order.trang_thai_don_hang !== 'HUY_HANG' && (
            <ol className="customer-order-progress" aria-label="Tiến trình đơn hàng">
              {customerOrderProgress(order).map((step) => (
                <li
                  key={step.title}
                  className={`is-${step.state}`}
                  aria-current={step.state === 'active' ? 'step' : undefined}
                >
                  <span className="customer-order-step-icon" aria-hidden="true">
                    {step.state === 'done' ? (
                      <Check size={16} />
                    ) : step.state === 'active' ? (
                      <span />
                    ) : null}
                  </span>
                  <span>{step.title}</span>
                </li>
              ))}
            </ol>
          )}
          {(order?.tiep_nhan?.thong_bao ||
            order?.tiep_nhan?.ngay_hen_co_hang ||
            order?.tiep_nhan?.dieu_kien_noi_dung) && (
            <div className="customer-order-intake">
              {order.tiep_nhan.thong_bao && <p role="status">{order.tiep_nhan.thong_bao}</p>}
              {order.tiep_nhan.ngay_hen_co_hang && (
                <p>
                  Mốc cửa hàng hẹn có hàng{' '}
                  <strong>{formatDateTimeVN(order.tiep_nhan.ngay_hen_co_hang)}</strong>
                </p>
              )}
              {order.tiep_nhan.dieu_kien_noi_dung && (
                <details>
                  <summary>Điều kiện đặt chờ đã đồng ý</summary>
                  <p>{order.tiep_nhan.dieu_kien_noi_dung}</p>
                  {order.tiep_nhan.ngay_dong_y_cho_hang && (
                    <small>{formatDateTimeVN(order.tiep_nhan.ngay_dong_y_cho_hang)}</small>
                  )}
                </details>
              )}
            </div>
          )}
        </section>
        <div className="customer-order-content">
          {loading && (
            <p className="customer-order-message" role="status">
              Đang tải đơn hàng...
            </p>
          )}

          {!loading && !order && (
            <div className="customer-order-message is-error">
              <p role="alert">
                <strong>Không tải được đơn hàng.</strong> {loadError?.message}
              </p>
              {loadError?.status === 401 ? (
                <Link className="customer-order-button" to="/login">
                  Đăng nhập lại
                </Link>
              ) : (
                <button
                  type="button"
                  className="customer-order-button"
                  onClick={() => setLoadAttempt((attempt) => attempt + 1)}
                >
                  Thử lại
                </button>
              )}
            </div>
          )}
          {order && loadError && (
            <p className="customer-order-message is-error" role="alert">
              {loadError.message}
            </p>
          )}

          {waitingCod && (
            <div className="customer-order-cod-notice" role="status">
              Bạn đã nhận hàng và thanh toán COD cho đối tác giao hàng. Cửa hàng đang đối soát khoản
              tiền này. Bạn không cần thanh toán lại.
            </div>
          )}

          {order && (
            <>
              <div className="customer-order-grid">
                <section className="customer-order-card customer-order-products">
                  <h2 className="customer-order-card-title" id="customer-order-products-title">
                    <Package size={19} aria-hidden="true" /> Sản phẩm đặt mua
                  </h2>
                  {order.san_pham?.length ? (
                    <table
                      className="customer-order-table"
                      role="table"
                      aria-labelledby="customer-order-products-title"
                    >
                      <thead>
                        <tr>
                          <th scope="col">Sản phẩm</th>
                          <th scope="col">Đơn giá</th>
                          <th scope="col">Số lượng</th>
                          <th scope="col">Khách trả</th>
                        </tr>
                      </thead>
                      <tbody>
                        {order.san_pham.map((item) => (
                          <tr key={item.chi_tiet_don_hang_id}>
                            <td className="customer-order-product-cell">
                              <div className="customer-order-product-info">
                                <OrderProductImage item={item} />

                                <div>
                                  <h3>{item.ten_san_pham || `Phiên bản #${item.phien_ban_id}`}</h3>

                                  <OrderLineNotice item={item} />

                                  {item.loai_san_pham === 'BO_PC' ? (
                                    <p>Bộ PC</p>
                                  ) : (
                                    item.ten_phien_ban && <p>{item.ten_phien_ban}</p>
                                  )}
                                </div>
                              </div>

                              {item.loai_san_pham === 'BO_PC' && (
                                <ComboContents items={item.thanh_phan || []} order compact />
                              )}
                            </td>
                            <td data-label="Đơn giá">{money(item.don_gia)}</td>
                            <td data-label="Số lượng">{item.so_luong}</td>
                            <td data-label="Khách trả" className="customer-order-line-total">
                              <OrderLineAmount item={item} />
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  ) : (
                    <p className="customer-order-card-text">Chưa có thông tin sản phẩm.</p>
                  )}
                </section>
                <aside
                  className="customer-order-sidebar"
                  aria-label="Thông tin và chi phí đơn hàng"
                >
                  <section className="customer-order-card customer-order-costs">
                    <h2 className="customer-order-card-title">
                      <ReceiptText size={19} aria-hidden="true" /> Chi phí đơn hàng
                    </h2>
                    <dl>
                      <div>
                        <dt>Tạm tính</dt>
                        <dd>{money(order.tong_tien_hang)}</dd>
                      </div>
                      <div>
                        <dt>Phí vận chuyển</dt>
                        <dd>
                          {order.phi_giao_hang != null && Number(order.phi_giao_hang) === 0
                            ? 'Miễn phí'
                            : money(order.phi_giao_hang)}
                        </dd>
                      </div>
                      <div>
                        <dt>Giảm giá</dt>
                        <dd>
                          {Number(order.tien_chiet_khau) > 0
                            ? `−${money(order.tien_chiet_khau)}`
                            : money(order.tien_chiet_khau)}
                        </dd>
                      </div>
                      <div>
                        <dt>VAT</dt>
                        <dd>{money(order.tong_tien_vat)}</dd>
                      </div>
                    </dl>
                    <div className="customer-order-grand-total">
                      <strong>Tổng thanh toán</strong>
                      <strong>{money(order.tong_thanh_toan)}</strong>
                    </div>
                    <dl className="customer-order-payment-details">
                      <div>
                        <dt>Phương thức</dt>
                        <dd>{label(order.phuong_thuc_thanh_toan)}</dd>
                      </div>
                      <div>
                        <dt>Thanh toán</dt>
                        <dd>
                          <span
                            className={`customer-order-payment${waitingCod || order.trang_thai_thanh_toan === 'DA_THANH_TOAN' ? ' is-paid' : ''}`}
                          >
                            {waitingCod
                              ? 'Đã thanh toán COD cho đối tác'
                              : label(order.trang_thai_thanh_toan)}
                          </span>
                        </dd>
                      </div>
                    </dl>
                  </section>
                  <section className="customer-order-card">
                    <h2 className="customer-order-card-title">
                      <Truck size={19} aria-hidden="true" /> Thông tin người nhận
                    </h2>
                    <dl>
                      <div>
                        <dt>Họ tên</dt>
                        <dd>{order.ten_nguoi_nhan || '—'}</dd>
                      </div>
                      <div>
                        <dt>Điện thoại</dt>
                        <dd>{order.sdt_nguoi_nhan || '—'}</dd>
                      </div>
                      <div>
                        <dt>Nhận hàng</dt>
                        <dd>{label(order.hinh_thuc_nhan_hang)}</dd>
                      </div>
                      {order.hinh_thuc_nhan_hang !== 'NHAN_TAI_CUA_HANG' && (
                        <div>
                          <dt>Địa chỉ</dt>
                          <dd>{order.dia_chi_giao_hang || '—'}</dd>
                        </div>
                      )}
                      {order.ghi_chu && (
                        <div>
                          <dt>Ghi chú</dt>
                          <dd>{order.ghi_chu}</dd>
                        </div>
                      )}
                      <div>
                        <dt>Đóng gói</dt>
                        <dd>{label(order.trang_thai_dong_goi)}</dd>
                      </div>
                      <div>
                        <dt>Xuất kho</dt>
                        <dd>{label(order.trang_thai_xuat_kho)}</dd>
                      </div>
                    </dl>
                  </section>
                  {(order.khuyen_mai || Number(order.tien_chiet_khau) > 0) && (
                    <section className="customer-order-card">
                      <h2 className="customer-order-card-title">Khuyến mại</h2>
                      <OrderPromotionSummary order={order} />
                    </section>
                  )}
                </aside>
                <div className="customer-order-support">
                  {(canCancel || canReturn) && (
                    <section className="customer-order-card">
                      <h2 className="customer-order-card-title">Hỗ trợ đơn hàng</h2>
                      <div className="customer-order-actions">
                        {canReturn ? (
                          <>
                            <p>
                              Hạn yêu cầu trả hàng{' '}
                              <strong>
                                {formatDateTimeVN(new Date(returnDeadline).toISOString())}
                              </strong>
                            </p>
                            <button
                              type="button"
                              className="customer-order-button"
                              disabled={busy}
                              onClick={openReturn}
                            >
                              YÊU CẦU TRẢ HÀNG
                            </button>
                          </>
                        ) : (
                          <>
                            <p>Bạn có thể hủy đơn trước khi đơn được xuất kho.</p>
                            <button
                              type="button"
                              className="customer-order-button customer-order-button--cancel"
                              disabled={busy}
                              onClick={() => {
                                setError('');
                                setDialog({
                                  type: 'cancel',
                                  reason: cancelAttempt.current?.body?.ly_do || '',
                                });
                              }}
                            >
                              Hủy đơn hàng
                            </button>
                          </>
                        )}
                      </div>
                    </section>
                  )}
                  <section className="customer-order-card">
                    <h2 className="customer-order-card-title">
                      <ShieldCheck size={19} aria-hidden="true" /> Thiết bị và bảo hành
                    </h2>
                    <SoldDevices order={order} />
                  </section>
                  {order.trang_thai_don_hang === 'HOAN_THANH' && (
                    <section className="customer-order-card">
                      <h2 className="customer-order-card-title">Lịch sử trả hàng</h2>
                      {returnsError ? (
                        <p className="customer-order-card-text" role="status">
                          Chưa thể tải lịch sử trả hàng.
                        </p>
                      ) : !returns ? (
                        <p className="customer-order-card-text" role="status">
                          Đang tải lịch sử trả hàng…
                        </p>
                      ) : returns.length === 0 ? (
                        <p className="customer-order-card-text">Chưa có yêu cầu trả hàng.</p>
                      ) : (
                        <ul className="customer-order-returns">
                          {returns.map((item) => (
                            <li key={item.id}>
                              <strong>{item.ma_tra_hang}</strong>
                              <span>
                                {returnLabels[item.trang_thai_tra_hang] || item.trang_thai_tra_hang}
                              </span>
                              <strong>{money(item.tong_tien_hoan)}</strong>
                            </li>
                          ))}
                        </ul>
                      )}
                    </section>
                  )}
                </div>
              </div>
            </>
          )}
        </div>
      </main>

      {dialog && (
        <OrderModal
          className="customer-order-dialog"
          showClose
          scrollBody
          title={dialog.type === 'cancel' ? 'HỦY ĐƠN HÀNG' : 'YÊU CẦU TRẢ HÀNG'}
          busy={busy}
          close={() => setDialog(null)}
          submit={submitDialog}
          error={
            dialog.type === 'return' && !canReturn ? 'Đơn hàng đã hết hạn yêu cầu trả hàng.' : error
          }
          disabled={
            !dialog.reason.trim() ||
            !returnQuantityValid ||
            (dialog.type === 'return' && !canReturn)
          }
        >
          {dialog.type === 'return' && (
            <>
              {(order.san_pham || []).map((item) => (
                <label className="order-operation-field" key={item.chi_tiet_don_hang_id}>
                  <span>
                    {item.ten_san_pham} · {item.ten_phien_ban}
                  </span>
                  <input
                    type="number"
                    min="0"
                    max={item.so_luong}
                    step="1"
                    value={dialog.quantities[item.chi_tiet_don_hang_id]}
                    onChange={(event) =>
                      updateDialog('quantities', {
                        ...dialog.quantities,
                        [item.chi_tiet_don_hang_id]: event.target.value,
                      })
                    }
                  />
                </label>
              ))}

              <label className="order-operation-field">
                <span>HÌNH THỨC HOÀN TIỀN</span>
                <FormDropdown
                  aria-label="HÌNH THỨC HOÀN TIỀN"
                  value={dialog.method}
                  onChange={(event) => updateDialog('method', event.target.value)}
                >
                  <option value="CHUYEN_KHOAN">Chuyển khoản</option>
                  <option value="TIEN_MAT">Tiền mặt</option>
                </FormDropdown>
              </label>

              <label className="order-operation-field">
                <span>GHI CHÚ</span>
                <textarea
                  value={dialog.note}
                  onChange={(event) => updateDialog('note', event.target.value)}
                />
              </label>

              <p>Số lượng còn được trả và điều kiện trả hàng sẽ được kiểm tra khi gửi yêu cầu.</p>
            </>
          )}

          <label className="order-operation-field">
            <span>LÝ DO *</span>
            <textarea
              required
              maxLength={255}
              value={dialog.reason}
              disabled={busy || (dialog.type === 'cancel' && Boolean(cancelAttempt.current))}
              onChange={(event) => updateDialog('reason', event.target.value)}
            />
          </label>
        </OrderModal>
      )}

      <Footer />
    </div>
  );
}

function OrderProductImage({ item }) {
  const [failedUrl, setFailedUrl] = useState(null);
  return item.anh_dai_dien && failedUrl !== item.anh_dai_dien ? (
    <img
      className="customer-order-product-image"
      src={item.anh_dai_dien}
      alt=""
      loading="lazy"
      onError={() => setFailedUrl(item.anh_dai_dien)}
    />
  ) : (
    <div className="customer-order-product-image customer-order-no-image">
      <ImageOff size={20} aria-hidden="true" />
      <span>Chưa có ảnh</span>
    </div>
  );
}
