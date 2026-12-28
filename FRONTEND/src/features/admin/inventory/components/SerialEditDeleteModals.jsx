import { useEffect, useState } from 'react';
import { HiX } from 'react-icons/hi';
import { FormDropdown } from '../../../../shared/components/ui/FilterDropdown';
import { SERIAL_STATUS_META } from '../api/serialApi';

export function SerialEditModal({ serialItem, onClose, onSave }) {
  const [serialCode, setSerialCode] = useState(serialItem?.serial || '');
  const [barcode, setBarcode] = useState(serialItem?.barcode || '');
  const [status, setStatus] = useState(serialItem?.status || 'TRONG_KHO');
  const [recallBlocked, setRecallBlocked] = useState(Boolean(serialItem?.recallBlocked));
  const [validationError, setValidationError] = useState('');

  useEffect(() => {
    if (!serialItem) return undefined;
    setSerialCode(serialItem.serial || '');
    setBarcode(serialItem.barcode || '');
    setStatus(serialItem.status || 'TRONG_KHO');
    setRecallBlocked(Boolean(serialItem.recallBlocked));
    setValidationError('');

    const onKeyDown = (event) => {
      if (event.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', onKeyDown);
    return () => document.removeEventListener('keydown', onKeyDown);
  }, [serialItem, onClose]);

  if (!serialItem) return null;

  const handleSubmit = (event) => {
    event.preventDefault();
    const trimmedSerial = serialCode.trim();
    if (!trimmedSerial) {
      setValidationError('Vui lòng nhập số serial.');
      return;
    }

    onSave({
      serial: trimmedSerial,
      barcode: barcode.trim(),
      status,
      recallBlocked,
    });
  };

  return (
    <div
      className="serial-status-modal"
      role="presentation"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <section role="dialog" aria-modal="true" aria-labelledby="serial-edit-modal-title">
        <header>
          <div>
            <span aria-hidden="true" />
            <div>
              <h2 id="serial-edit-modal-title">SỬA SERIAL</h2>
              <p>{serialItem.productName || serialItem.version || serialItem.serial}</p>
            </div>
          </div>
          <button type="button" onClick={onClose} aria-label="Đóng">
            <HiX size={21} />
          </button>
        </header>

        <form onSubmit={handleSubmit}>
          <div className="serial-status-modal__body serial-edit-modal__body">
            <label htmlFor="edit-serial-code">Số Serial</label>
            <input
              id="edit-serial-code"
              type="text"
              value={serialCode}
              maxLength={100}
              onChange={(event) => {
                setSerialCode(event.target.value);
                if (validationError) setValidationError('');
              }}
              placeholder="Nhập số serial..."
              autoFocus
            />

            <label htmlFor="edit-serial-barcode">Mã vạch / SKU</label>
            <input
              id="edit-serial-barcode"
              type="text"
              value={barcode}
              maxLength={100}
              onChange={(event) => setBarcode(event.target.value)}
              placeholder="Nhập mã vạch / SKU..."
            />

            <label htmlFor="edit-serial-status">Trạng thái</label>
            <FormDropdown
              id="edit-serial-status"
              value={status}
              onChange={(event) => setStatus(event.target.value)}
            >
              {Object.entries(SERIAL_STATUS_META).map(([code, meta]) => (
                <option key={code} value={code}>
                  {meta.label}
                </option>
              ))}
            </FormDropdown>

            <label className="serial-edit-checkbox">
              <input
                type="checkbox"
                checked={recallBlocked}
                onChange={(event) => setRecallBlocked(event.target.checked)}
              />
              <span>Đánh dấu thu hồi · chặn bán</span>
            </label>

            {validationError && (
              <p className="serial-edit-error" role="alert">
                {validationError}
              </p>
            )}
          </div>

          <footer>
            <button type="button" className="serial-modal-cancel" onClick={onClose}>
              HỦY
            </button>
            <button type="submit" className="serial-modal-save" disabled={!serialCode.trim()}>
              LƯU THAY ĐỔI
            </button>
          </footer>
        </form>
      </section>
    </div>
  );
}

export function SerialDeleteModal({ serialItem, onClose, onConfirm }) {
  useEffect(() => {
    if (!serialItem) return undefined;
    const onKeyDown = (event) => {
      if (event.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', onKeyDown);
    return () => document.removeEventListener('keydown', onKeyDown);
  }, [serialItem, onClose]);

  if (!serialItem) return null;

  return (
    <div
      className="serial-status-modal"
      role="presentation"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <section role="dialog" aria-modal="true" aria-labelledby="serial-delete-modal-title">
        <header>
          <div>
            <span aria-hidden="true" />
            <div>
              <h2 id="serial-delete-modal-title">XÓA SERIAL</h2>
              <p>{serialItem.serial}</p>
            </div>
          </div>
          <button type="button" onClick={onClose} aria-label="Đóng">
            <HiX size={21} />
          </button>
        </header>

        <div className="serial-status-modal__body">
          <p className="serial-delete-confirm-text">
            Bạn có chắc chắn muốn xóa serial <strong>{serialItem.serial}</strong>
            {serialItem.productName ? ` (${serialItem.productName})` : ''} khỏi danh sách quản lý
            serial không?
          </p>
        </div>

        <footer>
          <button type="button" className="serial-modal-cancel" onClick={onClose}>
            HỦY
          </button>
          <button type="button" className="serial-modal-save" onClick={onConfirm}>
            XÓA SERIAL
          </button>
        </footer>
      </section>
    </div>
  );
}
