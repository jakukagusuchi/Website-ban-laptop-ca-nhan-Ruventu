import AdminHelp from '../shared/components/ui/AdminHelp';
import { useEffect, useId, useState } from 'react';
import { SlidersHorizontal, Type, Wrench } from 'lucide-react';
import { findFontOption, FONT_OPTIONS } from '../typography/fontOptions';
import FontSizeControl from '../typography/FontSizeControl';
import SalesOperationsSettings from './SalesOperationsSettings';
import { getSystemStatus, saveMaintenance, saveTypography, SETTINGS_CHANGED } from './settingsApi';
import './SystemSettings.css';

const tabs = [
  { id: 'appearance', label: 'Giao diện', icon: Type },
  { id: 'operations', label: 'Vận hành', icon: SlidersHorizontal },
  { id: 'maintenance', label: 'Bảo trì', icon: Wrench },
];

export default function SystemSettings() {
  const id = useId();
  const [status, setStatus] = useState(null);
  const [loadError, setLoadError] = useState('');
  const [reload, setReload] = useState(0);
  const [tab, setTab] = useState('appearance');
  const [operationsOpened, setOperationsOpened] = useState(false);
  const [fontDraft, setFontDraft] = useState({});
  const [fontSaving, setFontSaving] = useState(false);
  const [fontError, setFontError] = useState('');
  const [fontNotice, setFontNotice] = useState('');
  const [maintenanceIntent, setMaintenanceIntent] = useState(null);
  const [maintenanceSaving, setMaintenanceSaving] = useState(false);
  const [maintenanceError, setMaintenanceError] = useState('');
  const [maintenanceNotice, setMaintenanceNotice] = useState('');

  useEffect(() => {
    let active = true;
    let sequence = 0;
    function refresh(force = false) {
      const request = ++sequence;
      getSystemStatus({ force }).then((next) => {
        if (active && request === sequence) { setStatus(next); setLoadError(''); }
      }).catch((error) => {
        if (active && request === sequence) {
          setLoadError(error.message || 'Không thể tải cài đặt.');
        }
      });
    }
    const onSettingsChanged = () => refresh(true);
    const onFocus = () => refresh();
    refresh(reload > 0);
    window.addEventListener(SETTINGS_CHANGED, onSettingsChanged);
    window.addEventListener('focus', onFocus);
    return () => {
      active = false;
      window.removeEventListener(SETTINGS_CHANGED, onSettingsChanged);
      window.removeEventListener('focus', onFocus);
    };
  }, [reload]);

  const canManage = status?.canManage === true;
  const visibleTabs = canManage ? tabs : tabs.slice(0, 1);
  const activeTab = canManage ? tab : 'appearance';
  const font = { ...status, ...fontDraft };
  const fontDirty = font.fontFamily !== status?.fontFamily || font.fontSize !== status?.fontSize;
  const tabId = (key) => `${id}-tab-${key}`;
  const panelId = (key) => `${id}-panel-${key}`;

  function selectTab(next) {
    setTab(next);
    if (next === 'operations') setOperationsOpened(true);
    if (next !== 'maintenance' && !maintenanceSaving) setMaintenanceIntent(null);
  }

  function navigateTabs(event) {
    const buttons = Array.from(event.currentTarget.querySelectorAll('[role="tab"]'));
    const current = buttons.indexOf(event.target);
    if (current < 0) return;
    let next;
    switch (event.key) {
      case 'ArrowRight': next = (current + 1) % buttons.length; break;
      case 'ArrowLeft': next = (current - 1 + buttons.length) % buttons.length; break;
      case 'Home': next = 0; break;
      case 'End': next = buttons.length - 1; break;
      default: return;
    }
    event.preventDefault();
    buttons[next].focus();
    selectTab(visibleTabs[next].id);
  }

  function changeFont(key, value) {
    if (font[key] === value) return;
    setFontDraft(current => ({ ...current, [key]: value }));
    setFontError('');
    setFontNotice('');
  }

  async function submitFont(event) {
    event.preventDefault();
    if (!canManage || !fontDirty || fontSaving) return;
    setFontSaving(true);
    setFontError('');
    setFontNotice('');
    try {
      const saved = await saveTypography({ fontFamily: font.fontFamily, fontSize: font.fontSize });
      setStatus(current => ({ ...current, ...saved }));
      setFontDraft({});
      setFontNotice('Đã lưu giao diện.');
    } catch (error) {
      setFontError(error.message || 'Không thể lưu giao diện.');
    } finally {
      setFontSaving(false);
    }
  }

  async function confirmMaintenance() {
    if (!canManage || maintenanceIntent === null || maintenanceSaving) return;
    setMaintenanceSaving(true);
    setMaintenanceError('');
    try {
      const next = await saveMaintenance(maintenanceIntent);
      setStatus(current => ({ ...current, maintenance: next.maintenance }));
      setMaintenanceIntent(null);
      setMaintenanceNotice(next.maintenance ? 'Đã bật chế độ bảo trì.' : 'Đã tắt chế độ bảo trì.');
    } catch (error) {
      setMaintenanceError(error.message || 'Không thể cập nhật chế độ bảo trì.');
    } finally {
      setMaintenanceSaving(false);
    }
  }

  return (
    <section className="system-settings" aria-labelledby={`${id}-title`}>
      <header><h2 id={`${id}-title`}>Cài đặt hệ thống</h2></header>
      {!status && <div className="system-settings__body">
        {loadError ? <>
          <p role="alert" className="system-settings__error">{loadError}</p>
          <button type="button" className="system-settings__toggle" onClick={() => {
            setLoadError('');
            setReload(n => n + 1);
          }}>Tải lại cài đặt</button>
        </> : <p role="status">Đang tải cài đặt…</p>}
      </div>}

      {status && <>
        <div className="system-settings__tabs" role="tablist" aria-label="Nhóm cài đặt" onKeyDown={navigateTabs}>
          {visibleTabs.map(({ id: key, label, icon: Icon }) => (
            <button key={key} type="button" id={tabId(key)} role="tab" aria-controls={panelId(key)}
              aria-selected={key === activeTab} tabIndex={key === activeTab ? 0 : -1} onClick={() => selectTab(key)}>
              <Icon size={17} aria-hidden="true" /> {label}
            </button>
          ))}
        </div>

        <div className="system-settings__body" id={panelId('appearance')} role="tabpanel"
          aria-labelledby={tabId('appearance')} hidden={activeTab !== 'appearance'}>
          <form onSubmit={submitFont}>
            <div className="admin-heading-with-help system-settings__help-heading">
              <h3>Phông chữ và cỡ chữ</h3>
              <AdminHelp>Áp dụng chung cho trang quản trị và trang bán hàng sau khi lưu.</AdminHelp>
            </div>
            {!canManage && <p>Chỉ quản trị viên có thể thay đổi giao diện chung.</p>}
            <div className="system-settings__appearance">
              <fieldset disabled={!canManage || fontSaving}>
                <div className="system-settings__font-choice">
                  <label htmlFor={`${id}-font`}>Phông chữ</label>
                  <select id={`${id}-font`} value={font.fontFamily}
                    onChange={event => changeFont('fontFamily', event.target.value)}>
                    {FONT_OPTIONS.map(option => <option key={option.name} value={option.name}>{option.name}</option>)}
                  </select>
                </div>
                <FontSizeControl value={font.fontSize} onChange={value => changeFont('fontSize', value)}
                  disabled={!canManage || fontSaving} />
              </fieldset>
              <div className="system-settings__preview">
                <span>Xem trước</span>
                <p style={{ fontFamily: findFontOption(font.fontFamily).family, fontSize: `${font.fontSize}px` }}>
                  Quản lý đơn hàng và tra cứu bảo hành
                </p>
              </div>
            </div>
            {fontError && <p role="alert" className="system-settings__error">{fontError}</p>}
            {fontNotice && <p role="status" className="system-settings__success">{fontNotice}</p>}
            {canManage && <div className="system-settings__actions">
              <button type="button" className="system-settings__toggle" disabled={!fontDirty || fontSaving}
                onClick={() => { setFontDraft({}); setFontError(''); setFontNotice(''); }}>Hủy thay đổi</button>
              <button type="submit" className="system-settings__save" disabled={!fontDirty || fontSaving} aria-busy={fontSaving}>
                {fontSaving ? 'Đang lưu…' : 'Lưu phông chữ và cỡ chữ'}
              </button>
            </div>}
          </form>
        </div>

        {canManage && <>
          <div className="system-settings__body" id={panelId('operations')} role="tabpanel"
            aria-labelledby={tabId('operations')} hidden={activeTab !== 'operations'}>
            {operationsOpened && <SalesOperationsSettings />}
          </div>
          <div className="system-settings__body" id={panelId('maintenance')} role="tabpanel"
            aria-labelledby={tabId('maintenance')} hidden={activeTab !== 'maintenance'}>
            <div className="system-settings__maintenance">
              <div>
                <div className="admin-heading-with-help system-settings__help-heading">
                  <h3>Chế độ bảo trì</h3>
                  <AdminHelp>Khi bật, chỉ quản trị viên được đăng nhập. Hệ thống chặn tạo đơn và thanh toán.</AdminHelp>
                </div>
              </div>
              <span className={`system-settings__state ${status.maintenance ? 'is-active' : ''}`}>
                {status.maintenance ? 'Đang bảo trì' : 'Hoạt động bình thường'}
              </span>
            </div>
            {maintenanceError && <p role="alert" className="system-settings__error">{maintenanceError}</p>}
            {maintenanceNotice && <p role="status" className="system-settings__success">{maintenanceNotice}</p>}
            {maintenanceIntent === null
              ? <div className="system-settings__actions">
                <button type="button" className="system-settings__toggle" onClick={() => {
                  setMaintenanceError('');
                  setMaintenanceNotice('');
                  setMaintenanceIntent(!status.maintenance);
                }}>{status.maintenance ? 'Tắt bảo trì' : 'Bật bảo trì'}</button>
              </div>
              : <div className="system-settings__confirm">
                <p>{maintenanceIntent ? 'Xác nhận giới hạn đăng nhập và giao dịch trên hệ thống.' : 'Xác nhận mở lại đăng nhập và giao dịch trên hệ thống.'}</p>
                <div className="system-settings__actions">
                  <button type="button" className="system-settings__toggle" disabled={maintenanceSaving}
                    onClick={() => { setMaintenanceIntent(null); setMaintenanceError(''); }}>Quay lại</button>
                  <button type="button" className="system-settings__save" disabled={maintenanceSaving}
                    aria-busy={maintenanceSaving} onClick={confirmMaintenance}>
                    {maintenanceSaving ? 'Đang cập nhật…' : maintenanceIntent ? 'Xác nhận bật bảo trì' : 'Xác nhận tắt bảo trì'}
                  </button>
                </div>
              </div>}
          </div>
        </>}
      </>}
    </section>
  );
}
