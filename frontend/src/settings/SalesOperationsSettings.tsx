import AdminHelp from '../shared/components/ui/AdminHelp';
import { useEffect, useId, useState } from 'react';
import { CalendarDays, Plus, X } from 'lucide-react';
import { getSalesOperations, saveSalesOperations } from './settingsApi';

const WEEK = [
  ['MONDAY', 'T2'], ['TUESDAY', 'T3'], ['WEDNESDAY', 'T4'], ['THURSDAY', 'T5'],
  ['FRIDAY', 'T6'], ['SATURDAY', 'T7'], ['SUNDAY', 'CN'],
];
const numberFields = ['reviewMinutes', 'prepareMinutes', 'deliveryFee', 'backorderLongWaitHours'];
const maxClosedDates = 366;
const sortDates = (dates) => [...new Set(dates)].sort();

function salesPayload(values, holiday) {
  const body = {
    ...values,
    workingDays: [...values.workingDays].sort(),
    closedDates: sortDates(holiday ? [...values.closedDates, holiday] : values.closedDates),
  };
  for (const key of numberFields) body[key] = values[key] === '' ? '' : Number(values[key]);
  for (const key of ['opensAt', 'closesAt']) {
    if (body[key].length === 5) body[key] += ':00';
  }
  return body;
}

export default function SalesOperationsSettings() {
  const title = useId();
  const [values, setValues] = useState(null);
  const [savedValues, setSavedValues] = useState(null);
  const [holiday, setHoliday] = useState('');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [saving, setSaving] = useState(false);
  const [reload, setReload] = useState(0);

  useEffect(() => {
    const request = new AbortController();
    getSalesOperations(request.signal)
      .then((data) => {
        if (!request.signal.aborted) {
          setValues(data);
          setSavedValues(data);
        }
      })
      .catch((reason) => { if (!request.signal.aborted) setError(reason.message); });
    return () => request.abort();
  }, [reload]);

  const body = values ? salesPayload(values, holiday) : null;
  const dirty = body && savedValues && JSON.stringify(body) !== JSON.stringify(salesPayload(savedValues));
  const duplicateHoliday = Boolean(holiday && values?.closedDates.includes(holiday));
  const dateLimitReached = values?.closedDates.length >= maxClosedDates;

  function change(key, value) {
    setValues((current) => ({ ...current, [key]: value }));
    setNotice('');
    setError('');
  }

  function addHoliday() {
    if (!holiday || duplicateHoliday || dateLimitReached) return;
    change('closedDates', sortDates([...values.closedDates, holiday]));
    setHoliday('');
  }

  async function save(event) {
    event.preventDefault();
    if (!dirty || saving) return;
    setNotice('');
    setError('');
    if (!values.workingDays.length) {
      setError('Chọn ít nhất một ngày làm việc.');
      return;
    }
    if (body.closedDates.length > maxClosedDates) {
      setError(`Chỉ có thể lưu tối đa ${maxClosedDates} ngày nghỉ riêng.`);
      return;
    }
    setSaving(true);
    try {
      const saved = await saveSalesOperations(body);
      setValues(saved);
      setSavedValues(saved);
      setHoliday('');
      setNotice('Đã lưu cài đặt vận hành bán hàng.');
    } catch (reason) {
      setError(reason.message || 'Không thể lưu cài đặt vận hành.');
    } finally {
      setSaving(false);
    }
  }

  function numberField(key, label, min, max, step = 1) {
    return (
      <label className="sales-settings__field">
        {label}
        <input type="number" min={min} max={max} step={step} required
          value={values[key]} onChange={(event) => change(key, event.target.value)} />
      </label>
    );
  }

  return (
    <section className="sales-settings" aria-labelledby={title}>
      <h3 id={title}>Vận hành bán hàng</h3>
      {error && <p className="system-settings__error" role="alert">{error}</p>}
      {notice && <p role="status" className="system-settings__success">{notice}</p>}
      {!values && (error
        ? <button className="system-settings__toggle" type="button" onClick={() => {
          setError('');
          setReload(n => n + 1);
        }}>Tải lại</button>
        : <p role="status">Đang tải cài đặt vận hành…</p>)}
      {values && (
        <form onSubmit={save}>
          <fieldset className="sales-settings__sections" disabled={saving}>
            <fieldset className="sales-settings__group sales-settings__schedule">
              <legend>
                <span className="admin-heading-with-help">
                  <CalendarDays size={15} aria-hidden="true" /> Lịch tiếp nhận đơn
                  <AdminHelp>Đơn ngoài giờ vẫn được tiếp nhận. Khi tắt lịch, hạn xử lý tính liên tục.</AdminHelp>
                </span>
              </legend>
              <label className="sales-settings__check">
                <input type="checkbox" checked={values.scheduleEnabled}
                  onChange={(event) => change('scheduleEnabled', event.target.checked)} />
                Áp dụng lịch làm việc
              </label>
              <div className="sales-settings__pair">
                {[['opensAt', 'Giờ mở cửa'], ['closesAt', 'Giờ đóng cửa']].map(([key, label]) => (
                  <label className="sales-settings__field" key={key}>
                    {label}
                    <input type="time" step={1} required value={values[key]}
                      onChange={(event) => change(key, event.target.value)} />
                  </label>
                ))}
              </div>
              <fieldset className="sales-settings__week">
                <legend>Ngày làm việc</legend>
                <div>
                  {WEEK.map(([key, label], index) => (
                    <label key={key}>
                      <input type="checkbox" checked={values.workingDays.includes(key)}
                        aria-label={index === 6 ? 'Chủ nhật' : `Thứ ${index + 2}`}
                        onChange={(event) => change('workingDays', event.target.checked
                          ? [...values.workingDays, key] : values.workingDays.filter((day) => day !== key))} />
                      {label}
                    </label>
                  ))}
                </div>
              </fieldset>
              <div className="sales-settings__date">
                <label className="sales-settings__field">
                  Ngày nghỉ riêng
                  <input type="date" value={holiday} onChange={(event) => {
                    setHoliday(event.target.value);
                    setNotice('');
                    setError('');
                  }}
                    onKeyDown={(event) => { if (event.key === 'Enter') { event.preventDefault(); addHoliday(); } }} />
                </label>
                <button type="button" className="system-settings__toggle"
                  disabled={!holiday || duplicateHoliday || dateLimitReached} onClick={addHoliday}>
                  <Plus size={14} aria-hidden="true" /> Thêm ngày
                </button>
              </div>
              {duplicateHoliday && <p role="status">Ngày này đã có trong danh sách nghỉ.</p>}
              {dateLimitReached && <p role="status">Đã đạt giới hạn {maxClosedDates} ngày nghỉ riêng.</p>}
              {values.closedDates.length > 0 && (
                <ul className="sales-settings__dates" aria-label="Ngày nghỉ đã chọn">
                  {sortDates(values.closedDates).map((day) => (
                    <li key={day}>
                      <time dateTime={day}>{day.split('-').reverse().join('/')}</time>
                      <button type="button" aria-label={`Xóa ngày nghỉ ${day.split('-').reverse().join('/')}`}
                        onClick={() => change('closedDates', values.closedDates.filter((value) => value !== day))}>
                        <X size={14} aria-hidden="true" />
                      </button>
                    </li>
                  ))}
                </ul>
              )}
            </fieldset>
            <fieldset className="sales-settings__group">
              <legend>Thời hạn xử lý đơn</legend>
              <div className="sales-settings__pair">
                {numberField('reviewMinutes', 'Duyệt đơn (phút)', 1, 10080)}
                {numberField('prepareMinutes', 'Chuẩn bị đơn (phút)', 1, 10080)}
              </div>
            </fieldset>
            <fieldset className="sales-settings__group">
              <legend>Phí giao hàng website</legend>
              {numberField('deliveryFee', 'Phí giao hàng (₫)', 0, 999999999.99, 0.01)}
            </fieldset>
            <fieldset className="sales-settings__group">
              <legend>Thông báo hàng về</legend>
              <label className="sales-settings__check">
                <input type="checkbox" checked={values.stockNotificationWebsiteEnabled}
                  onChange={(event) => change('stockNotificationWebsiteEnabled', event.target.checked)} />
                Mở đăng ký trên website
              </label>
            </fieldset>
            <fieldset className="sales-settings__group">
              <legend>
                <span className="admin-heading-with-help">
                  Mốc đánh dấu đơn chờ lâu
                  <AdminHelp>Mốc này dùng để đánh dấu trong danh sách chờ.</AdminHelp>
                </span>
              </legend>
              {numberField('backorderLongWaitHours', 'Đánh dấu sau (giờ)', 1, 8760)}
            </fieldset>
          </fieldset>
          <div className="system-settings__actions">
            <button type="button" className="system-settings__toggle" disabled={(!dirty && !holiday) || saving}
              onClick={() => { setValues(savedValues); setHoliday(''); setNotice(''); setError(''); }}>
              Hủy thay đổi
            </button>
            <button type="submit" className="system-settings__save" disabled={!dirty || saving} aria-busy={saving}>
              {saving ? 'Đang lưu…' : 'Lưu cài đặt vận hành'}
            </button>
          </div>
        </form>
      )}
    </section>
  );
}
