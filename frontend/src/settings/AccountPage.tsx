import { useEffect, useState } from 'react';
import { CircleUserRound } from 'lucide-react';
import { apiRequest } from '../auth/backendAuth';
import SystemSettings from './SystemSettings';

export default function AccountPage() {
  const [profile, setProfile] = useState(null);
  const [error, setError] = useState('');
  const [reload, setReload] = useState(0);
  useEffect(() => {
    const request = new AbortController();
    apiRequest('/api/v1/users/me', { signal: request.signal })
      .then((value) => { if (!request.signal.aborted) setProfile(value); })
      .catch((e) => { if (!request.signal.aborted) setError(e.message || 'Chưa tải được hồ sơ.'); });
    return () => request.abort();
  }, [reload]);

  return (
    <main className="account-page">
      <h1>Trang tài khoản</h1>
      <section className="account-page__profile" aria-labelledby="account-profile-title">
        <h2 id="account-profile-title"><CircleUserRound size={19} aria-hidden="true" /> Thông tin tài khoản</h2>
        {error && (
          <div className="account-page__profile-error">
            <p role="alert">{error}</p>
            <button type="button" className="system-settings__toggle" onClick={() => {
              setError('');
              setReload(n => n + 1);
            }}>Tải lại hồ sơ</button>
          </div>
        )}
        {!profile && !error && <p role="status">Đang tải thông tin…</p>}
        {profile && (
          <dl>
            <div><dt>Họ và tên</dt><dd>{profile.hoTen || 'Chưa cập nhật'}</dd></div>
            <div><dt>Email</dt><dd>{profile.email || 'Chưa cập nhật'}</dd></div>
            <div><dt>Số điện thoại</dt><dd>{profile.soDienThoai || 'Chưa cập nhật'}</dd></div>
          </dl>
        )}
      </section>
      <SystemSettings />
    </main>
  );
}
