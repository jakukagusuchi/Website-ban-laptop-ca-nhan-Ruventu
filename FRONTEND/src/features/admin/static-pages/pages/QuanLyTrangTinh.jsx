import { useEffect, useState } from 'react';
import { ArrowDown, ArrowUp, Image, Plus, RotateCcw, Save, Trash2 } from 'lucide-react';
import {
  loadStaticBanners,
  resetStaticBanners,
  saveStaticBanners,
} from '../../../../shared/staticBanners';
import {
  loadStaticNavItems,
  resetStaticNavItems,
  saveStaticNavItems,
} from '../../../../shared/staticNavItems';
import { categoryService } from '../../../../shared/services/categoryService';
import './QuanLyTrangTinh.css';

export default function QuanLyTrangTinh() {
  const [banners, setBanners] = useState(loadStaticBanners);
  const [navItems, setNavItems] = useState(loadStaticNavItems);
  const [categories, setCategories] = useState([]);
  const [selectedCategorySlug, setSelectedCategorySlug] = useState('');
  const [customLabel, setCustomLabel] = useState('');
  const [customUrl, setCustomUrl] = useState('');
  const [savedNotice, setSavedNotice] = useState('');
  const [errorNotice, setErrorNotice] = useState('');

  useEffect(() => {
    let active = true;
    categoryService
      .getOptions()
      .then((res) => {
        if (!active) return;
        const list = res?.danhMuc || [];
        setCategories(Array.isArray(list) ? list : []);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  const updateBanner = (id, patch) => {
    setBanners((prev) => prev.map((item) => (item.id === id ? { ...item, ...patch } : item)));
    setSavedNotice('');
    setErrorNotice('');
  };

  const updateNavItem = (id, patch) => {
    setNavItems((prev) => prev.map((item) => (item.id === id ? { ...item, ...patch } : item)));
    setSavedNotice('');
    setErrorNotice('');
  };

  const moveNavItem = (index, direction) => {
    const targetIndex = index + direction;
    if (targetIndex < 0 || targetIndex >= navItems.length) return;
    setNavItems((prev) => {
      const next = [...prev];
      const [moved] = next.splice(index, 1);
      next.splice(targetIndex, 0, moved);
      return next;
    });
    setSavedNotice('');
    setErrorNotice('');
  };

  const removeNavItem = (id) => {
    setNavItems((prev) => prev.filter((item) => item.id !== id));
    setSavedNotice('');
    setErrorNotice('');
  };

  const handleSelectCategory = (slug) => {
    setSelectedCategorySlug(slug);
    const matched = categories.find((cat) => cat.duongDanUrl === slug);
    if (matched) {
      setCustomLabel(matched.tenDanhMuc || '');
      setCustomUrl(`/category/${matched.duongDanUrl}`);
    }
  };

  const handleAddNavItem = () => {
    const label = customLabel.trim();
    if (!label) {
      setErrorNotice('Vui lòng nhập tên hiển thị cho mục danh mục mới.');
      setSavedNotice('');
      return;
    }

    const matchedCategory = categories.find((cat) => cat.duongDanUrl === selectedCategorySlug);
    const rawUrl = customUrl.trim();
    const isCategory = Boolean(matchedCategory) || rawUrl.startsWith('/category/');
    const slug = matchedCategory
      ? matchedCategory.duongDanUrl
      : rawUrl.startsWith('/category/')
        ? rawUrl.replace(/^\/category\//, '').split('?')[0]
        : '';

    const newItem = isCategory && slug
      ? {
          id: `cat-${slug}-${Date.now()}`,
          type: 'catalog',
          slug,
          label,
          visible: true,
        }
      : {
          id: `custom-${Date.now()}`,
          type: 'custom',
          label,
          to: rawUrl || '/',
          visible: true,
        };

    setNavItems((prev) => [...prev, newItem]);
    setSelectedCategorySlug('');
    setCustomLabel('');
    setCustomUrl('');
    setErrorNotice('');
    setSavedNotice('');
  };

  const handleFileChange = (id, file) => {
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        updateBanner(id, { imageUrl: reader.result });
      }
    };
    reader.readAsDataURL(file);
  };

  const handleSave = () => {
    try {
      saveStaticBanners(banners);
      saveStaticNavItems(navItems);
      setErrorNotice('');
      setSavedNotice('Đã lưu cấu hình banner và thanh danh mục trang chủ.');
    } catch {
      setSavedNotice('');
      setErrorNotice(
        'Dữ liệu lưu quá lớn vượt giới hạn lưu trữ trình duyệt. Vui lòng chọn ảnh nhẹ hơn hoặc dùng URL ảnh.'
      );
    }
  };

  const handleReset = () => {
    const defaultBanners = resetStaticBanners();
    const defaultNavs = resetStaticNavItems();
    setBanners(defaultBanners);
    setNavItems(defaultNavs);
    setErrorNotice('');
    setSavedNotice('Đã khôi phục cấu hình banner và thanh danh mục mặc định.');
  };

  return (
    <div className="static-page-admin">
      <div className="static-page-admin__header">
        <div>
          <h1>QUẢN LÝ TRANG TĨNH</h1>
          <p>
            Chỉnh sửa banner hiển thị trên trang chủ cửa hàng (lưu trực tiếp trên Frontend, không
            cần Backend).
          </p>
        </div>
        <div className="static-page-admin__actions">
          <button type="button" className="static-btn static-btn--ghost" onClick={handleReset}>
            <RotateCcw size={15} />
            Khôi phục mặc định
          </button>
          <button type="button" className="static-btn static-btn--primary" onClick={handleSave}>
            <Save size={15} />
            Lưu thay đổi
          </button>
        </div>
      </div>

      {savedNotice && <div className="static-page-admin__notice">{savedNotice}</div>}
      {errorNotice && (
        <div
          className="static-page-admin__notice"
          style={{ background: '#fff5f5', borderColor: '#dc2626', color: '#991b1b' }}
        >
          {errorNotice}
        </div>
      )}

      <section className="static-card">
        <div className="static-card__head">
          <h2>BANNER TRANG CHỦ</h2>
        </div>

        <div className="static-banner-list">
          {banners.map((banner) => (
            <div key={banner.id} className="static-banner-item">
              <div className="static-banner-item__preview">
                {banner.imageUrl ? (
                  <img src={banner.imageUrl} alt={banner.title || banner.slot} />
                ) : (
                  <div className="static-banner-item__placeholder">
                    <Image size={28} />
                    <span>Chưa chọn ảnh banner</span>
                  </div>
                )}
              </div>

              <div className="static-banner-item__fields">
                <div className="static-banner-item__top">
                  <strong>{banner.slot}</strong>
                  <label className="static-toggle">
                    <input
                      type="checkbox"
                      checked={Boolean(banner.active)}
                      onChange={(e) => updateBanner(banner.id, { active: e.target.checked })}
                    />
                    <span>{banner.active ? 'Đang hiển thị' : 'Đang ẩn'}</span>
                  </label>
                </div>

                <div className="static-field-grid">
                  <label className="static-field">
                    <span>TIÊU ĐỀ BANNER</span>
                    <input
                      type="text"
                      value={banner.title || ''}
                      onChange={(e) => updateBanner(banner.id, { title: e.target.value })}
                      placeholder="Nhập tiêu đề banner..."
                    />
                  </label>

                  <label className="static-field">
                    <span>NHÃN / BADGE</span>
                    <input
                      type="text"
                      value={banner.badge || ''}
                      onChange={(e) => updateBanner(banner.id, { badge: e.target.value })}
                      placeholder="VD: VGA - FLAGSHIP"
                    />
                  </label>

                  <label className="static-field">
                    <span>ĐƯỜNG DẪN KHI BẤM</span>
                    <input
                      type="text"
                      value={banner.linkUrl || ''}
                      onChange={(e) => updateBanner(banner.id, { linkUrl: e.target.value })}
                      placeholder="/san-pham"
                    />
                  </label>

                  {banner.id === 'hero-main' ? (
                    <label className="static-field">
                      <span>MÔ TẢ NGẮN</span>
                      <input
                        type="text"
                        value={banner.description || ''}
                        onChange={(e) => updateBanner(banner.id, { description: e.target.value })}
                        placeholder="Nhập mô tả ngắn..."
                      />
                    </label>
                  ) : (
                    <label className="static-field">
                      <span>GIÁ HIỂN THỊ</span>
                      <input
                        type="text"
                        value={banner.price || ''}
                        onChange={(e) => updateBanner(banner.id, { price: e.target.value })}
                        placeholder="VD: 24.990.000đ"
                      />
                    </label>
                  )}

                  <label className="static-field static-field--full">
                    <span>URL ẢNH BANNER</span>
                    <input
                      type="text"
                      value={banner.imageUrl || ''}
                      onChange={(e) => updateBanner(banner.id, { imageUrl: e.target.value })}
                      placeholder="Dán URL ảnh hoặc chọn tệp ảnh bên dưới..."
                    />
                  </label>

                  <label className="static-field static-field--full">
                    <span>TẢI ẢNH TỪ MÁY</span>
                    <input
                      type="file"
                      accept="image/*"
                      onChange={(e) => handleFileChange(banner.id, e.target.files?.[0])}
                    />
                  </label>
                </div>
              </div>
            </div>
          ))}
        </div>
      </section>

      <section className="static-card">
        <div className="static-card__head">
          <h2>THANH DANH MỤC TRANG CHỦ</h2>
        </div>

        <div className="static-nav-section">
          <div className="static-nav-add">
            <label className="static-field">
              <span>CHỌN TỪ DANH MỤC CÓ SẴN</span>
              <select
                value={selectedCategorySlug}
                onChange={(e) => handleSelectCategory(e.target.value)}
              >
                <option value="">-- Chọn danh mục (hoặc nhập tùy chỉnh bên cạnh) --</option>
                {categories.map((cat) => (
                  <option key={cat.id} value={cat.duongDanUrl}>
                    {cat.tenDanhMuc} (/category/{cat.duongDanUrl})
                  </option>
                ))}
              </select>
            </label>

            <label className="static-field">
              <span>TÊN HIỂN THỊ TRÊN THANH</span>
              <input
                type="text"
                value={customLabel}
                onChange={(e) => setCustomLabel(e.target.value)}
                placeholder="VD: Card đồ họa, Bàn phím..."
              />
            </label>

            <label className="static-field">
              <span>ĐƯỜNG DẪN</span>
              <input
                type="text"
                value={customUrl}
                onChange={(e) => setCustomUrl(e.target.value)}
                placeholder="VD: /category/vga hoặc /promotions"
              />
            </label>

            <button
              type="button"
              className="static-btn static-btn--primary"
              onClick={handleAddNavItem}
            >
              <Plus size={15} />
              Thêm danh mục
            </button>
          </div>

          <div className="static-nav-list">
            {navItems.map((item, index) => (
              <div key={item.id} className="static-nav-row">
                <div className="static-nav-order">
                  <span className="static-nav-index">{index + 1}</span>
                  <div className="static-nav-move">
                    <button
                      type="button"
                      className="static-icon-btn"
                      onClick={() => moveNavItem(index, -1)}
                      disabled={index === 0}
                      title="Di chuyển lên"
                      aria-label={`Đưa ${item.label} lên trước`}
                    >
                      <ArrowUp size={14} />
                    </button>
                    <button
                      type="button"
                      className="static-icon-btn"
                      onClick={() => moveNavItem(index, 1)}
                      disabled={index === navItems.length - 1}
                      title="Di chuyển xuống"
                      aria-label={`Đưa ${item.label} xuống sau`}
                    >
                      <ArrowDown size={14} />
                    </button>
                  </div>
                </div>

                <label className="static-field">
                  <span>TÊN HIỂN THỊ</span>
                  <input
                    type="text"
                    value={item.label}
                    onChange={(e) => updateNavItem(item.id, { label: e.target.value })}
                  />
                </label>

                <div className="static-nav-target">
                  <span className="static-nav-target__label">ĐƯỜNG DẪN</span>
                  <code>
                    {item.type === 'catalog' ? `/category/${item.slug}` : item.to || '/'}
                  </code>
                </div>

                <label className="static-toggle">
                  <input
                    type="checkbox"
                    checked={item.visible !== false}
                    onChange={(e) => updateNavItem(item.id, { visible: e.target.checked })}
                  />
                  <span>{item.visible !== false ? 'Hiển thị' : 'Đang ẩn'}</span>
                </label>

                <button
                  type="button"
                  className="static-icon-btn static-icon-btn--danger"
                  onClick={() => removeNavItem(item.id)}
                  title="Xóa khỏi thanh danh mục"
                  aria-label={`Xóa ${item.label}`}
                >
                  <Trash2 size={15} />
                </button>
              </div>
            ))}

            {navItems.length === 0 && (
              <div className="static-nav-empty">
                Chưa có mục nào trên thanh danh mục. Hãy thêm danh mục mới hoặc bấm Khôi phục mặc định.
              </div>
            )}
          </div>
        </div>
      </section>
    </div>
  );
}
