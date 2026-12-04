import AdminHelp from '../../shared/components/ui/AdminHelp';
import React, { useEffect, useRef, useState } from "react";
import { VIETNAM_LOCATIONS } from "../../data/vietnamLocations";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import Header from "../components/Header";
import Footer from "../components/Footer";
import { ArrowRight, Check, Edit, Lock, Package, ReceiptText } from "lucide-react";
import "./ProfilePage.css";
import { orderService } from "../../shared/services/orderService";
import TablePagination from '../../shared/components/ui/TablePagination';

import {
  errorMessage,
  formatDateTimeVN,
} from "../../shared/services/mutationUtils";

import { label, money } from "../../features/orders/api/orderApi";
import { FormDropdown } from "../../shared/components/ui/FilterDropdown";

const orderPageSize = 10;
const accountTabs = [
  ["profile", "Tài khoản của tôi"],
  ["orders", "Đơn hàng"],
  ["warranty", "Bảo hành"],
];

const ProfilePage = () => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const requestedTab = searchParams.get("tab");
  const activeTab = accountTabs.some(([tab]) => tab === requestedTab) ? requestedTab : "profile";
  const [user, setUser] = useState(null);
  const [isEditing, setIsEditing] = useState(false);

  // Local form state for edit simulation
  const [formData, setFormData] = useState({
    name: "",
    city: "Hà Nội",
    ward: "Cầu Giấy",
    address: "12 Đường Xuân Thủy, KĐT Dịch Vọng",
  });

  useEffect(() => {
    const storedUser = localStorage.getItem("user");
    if (storedUser) {
      const parsedUser = JSON.parse(storedUser);
      setUser(parsedUser);
      setFormData((prev) => ({ ...prev, name: parsedUser.name }));
    } else {
      navigate("/login");
    }
  }, [navigate]);

  const [orderPage, setOrderPage] = useState(1);
  const [ordersResult, setOrdersResult] = useState(null);
  const [ordersAttempt, setOrdersAttempt] = useState(0);
  const ordersHeading = useRef(null);

  const focusOrdersHeading = () => {
    ordersHeading.current?.focus({ preventScroll: true });
    ordersHeading.current?.scrollIntoView({ block: "center" });
  };

  useEffect(() => {
    if (!user || activeTab !== "orders") return undefined;

    const controller = new AbortController();

    orderService
      .getOrders(
        {
          page: orderPage - 1,
          limit: orderPageSize,
          sort: "ngay_tao,desc",
        },
        controller.signal,
      )
      .then((response) => {
        if (controller.signal.aborted) return;

        setOrdersResult({
          items: response.data.data?.items || [],
          total: Number(response.data.data?.pagination?.total_elements) || 0,
        });
      })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setOrdersResult({ error: errorMessage(error) });
        }
      });

    return () => controller.abort();
  }, [user, activeTab, orderPage, ordersAttempt]);

  if (!user) return null;

  const handleEditClick = () => {
    setIsEditing(true);
  };

  const handleCancelEdit = () => {
    setIsEditing(false);
    // Reset to current user state
    setFormData((prev) => ({ ...prev, name: user.name }));
  };

  const handleSaveEdit = () => {
    setIsEditing(false);
    // In simulation, update the local user state to persist UI
    const updatedUser = { ...user, name: formData.name };
    setUser(updatedUser);
    localStorage.setItem("user", JSON.stringify(updatedUser));
  };

  const handleChange = (e) => {
    const { name, value } = e.target;
    if (name === "city") {
      const defaultWard = VIETNAM_LOCATIONS[value]?.[0] || "";
      setFormData((prev) => ({ ...prev, city: value, ward: defaultWard }));
    } else {
      setFormData((prev) => ({ ...prev, [name]: value }));
    }
  };

  const renderProfileTab = () => (
    <div className="content-card">
      <header className="profile-card-header">
        <h3 className="profile-card-title">
          <span className="profile-card-accent" aria-hidden="true" />
          THÔNG TIN CÁ NHÂN
        </h3>
        {!isEditing && (
          <button className="btn-outline btn-outline--header" onClick={handleEditClick}>
            <Edit size={14} /> CHỈNH SỬA THÔNG TIN
          </button>
        )}
      </header>

      <div className="form-grid">
        <div className="form-group full-width">
          <label>HỌ VÀ TÊN</label>
          <input
            type="text"
            name="name"
            value={formData.name}
            onChange={handleChange}
            disabled={!isEditing}
            className={isEditing ? "input-editable" : "input-disabled"}
          />
        </div>

        <div className="form-row">
          <div className="form-group">
            <div className="label-with-tag">
              <label>EMAIL</label>
              <span className="tag">Không thể chỉnh sửa</span>
            </div>
            <div className="input-with-icon">
              <input
                type="text"
                value={user.email}
                disabled
                className="input-disabled"
              />
              <Lock size={14} className="lock-icon" />
            </div>
            <AdminHelp>Xác minh OTP để thay đổi email.</AdminHelp>
          </div>

          <div className="form-group">
            <div className="label-with-tag">
              <label>SỐ ĐIỆN THOẠI</label>
              <span className="tag">Không thể chỉnh sửa</span>
            </div>
            <div className="input-with-icon">
              <input
                type="text"
                value="0901 234 567"
                disabled
                className="input-disabled"
              />
              <Lock size={14} className="lock-icon" />
            </div>
            <AdminHelp>Liên hệ hỗ trợ để thay đổi số điện thoại.</AdminHelp>
          </div>
        </div>
      </div>

      <div className="divider"></div>

      <h3 className="card-title">ĐỊA CHỈ GIAO HÀNG MẶC ĐỊNH</h3>
      <div
        className="form-grid"
        style={{ marginBottom: isEditing ? "0" : "20px" }}
      >
        <div className="form-row">
          <div className="form-group">
            <label>TỈNH / THÀNH PHỐ</label>
            <FormDropdown aria-label="TỈNH / THÀNH PHỐ"
              name="city"
              value={formData.city}
              onChange={handleChange}
              disabled={!isEditing}
              className={
                isEditing
                  ? "input-editable select-editable"
                  : "input-disabled select-disabled"
              }
            >
              {Object.keys(VIETNAM_LOCATIONS).map((prov) => (
                <option key={prov} value={prov}>{prov}</option>
              ))}
            </FormDropdown>
          </div>
          <div className="form-group">
            <label>PHƯỜNG / XÃ</label>
            <FormDropdown aria-label="PHƯỜNG / XÃ"
              name="ward"
              value={formData.ward}
              onChange={handleChange}
              disabled={!isEditing}
              className={
                isEditing
                  ? "input-editable select-editable"
                  : "input-disabled select-disabled"
              }
            >
              {(VIETNAM_LOCATIONS[formData.city] || []).map((w) => (
                <option key={w} value={w}>{w}</option>
              ))}
            </FormDropdown>
          </div>
        </div>

        <div className="form-group full-width">
          <label>ĐỊA CHỈ CỤ THỂ</label>
          <input
            type="text"
            name="address"
            value={formData.address}
            onChange={handleChange}
            disabled={!isEditing}
            className={isEditing ? "input-editable" : "input-disabled"}
          />
        </div>
      </div>

      {isEditing ? (
        <div className="edit-actions">
          <button className="btn-primary" onClick={handleSaveEdit}>
            <Check size={16} /> LƯU THAY ĐỔI
          </button>
          <button className="btn-secondary" onClick={handleCancelEdit}>
            HỦY
          </button>
          <span className="edit-hint">
            Các thay đổi sẽ được lưu vào hồ sơ của bạn.
          </span>
        </div>
      ) : (
        <button className="btn-outline bottom-btn">
          <Lock size={14} /> ĐỔI MẬT KHẨU
        </button>
      )}
    </div>
  );

  const renderOrdersTab = () => (
    <section className="purchase-history" aria-labelledby="purchase-history-title">
      <header className="purchase-history__header">
        <ReceiptText size={24} aria-hidden="true" />
        <h1 id="purchase-history-title" ref={ordersHeading} tabIndex={-1}>Đơn mua hàng</h1>
      </header>

      {!ordersResult ? (
        <p className="purchase-history__notice" role="status">Đang tải đơn hàng…</p>
      ) : ordersResult.error ? (
        <div className="purchase-history__notice">
          <p role="alert"><strong>Không tải được đơn hàng.</strong> {ordersResult.error}</p>
          <button type="button" className="purchase-history__action" onClick={() => {
            focusOrdersHeading();
            setOrdersResult(null);
            setOrdersAttempt((attempt) => attempt + 1);
          }}>Thử lại</button>
        </div>
      ) : ordersResult.items.length === 0 ? (
        <div className="purchase-history__notice">
          <Package size={32} aria-hidden="true" />
          <p>Bạn chưa có đơn hàng.</p>
          <Link className="purchase-history__action" to="/">Khám phá sản phẩm <ArrowRight size={16} aria-hidden="true" /></Link>
        </div>
      ) : (
        <>
          <ul className="purchase-history__list">
            {ordersResult.items.map((order) => (
              <li key={order.id} className="purchase-order">
                <div className="purchase-order__heading">
                  <div>
                    <h2>{order.ma_don_hang}</h2>
                    <p>Ngày đặt {formatDateTimeVN(order.ngay_tao)}</p>
                  </div>
                  <span className="purchase-order__status" data-status={order.trang_thai_don_hang}>
                    {label(order.trang_thai_don_hang)}
                  </span>
                </div>
                <div className="purchase-order__body">
                  <dl className="purchase-order__facts">
                    <div><dt>Thanh toán</dt><dd>{label(order.trang_thai_thanh_toan)}</dd></div>
                    <div><dt>Số lượng</dt><dd>{order.so_luong_san_pham == null ? "—" : `${order.so_luong_san_pham} sản phẩm`}</dd></div>
                  </dl>
                  <div className="purchase-order__checkout">
                    <dl className="purchase-order__total"><dt>Tổng thanh toán</dt><dd>{money(order.tong_thanh_toan)}</dd></dl>
                    <Link className="purchase-history__action" to={`/order/${order.id}`} aria-label={`Xem chi tiết đơn ${order.ma_don_hang}`}>
                      Xem chi tiết <ArrowRight size={16} aria-hidden="true" />
                    </Link>
                  </div>
                </div>
              </li>
            ))}
          </ul>
          <footer className="purchase-history__footer">
            <span><strong>{ordersResult.total}</strong> đơn hàng</span>
            {ordersResult.total > orderPageSize && (
              <TablePagination
                totalItems={ordersResult.total}
                pageSize={orderPageSize}
                currentPage={orderPage}
                onPageChange={(page) => {
                  if (page === orderPage) return;
                  focusOrdersHeading();
                  setOrdersResult(null);
                  setOrderPage(page);
                }}
                showSummary={false}
                idPrefix="profile-orders"
              />
            )}
          </footer>
        </>
      )}
    </section>
  );

  const renderWarrantyTab = () => (
    <div className="content-card">
      <header className="profile-card-header">
        <h3 className="profile-card-title">
          <span className="profile-card-accent" aria-hidden="true" />
          THÔNG TIN BẢO HÀNH
        </h3>
      </header>
      <div className="list-container">
        <div className="list-item">
          <div className="item-info">
            <div className="item-title bold">ASUS ROG STRIX RTX 4080 OC</div>
            <div className="item-meta">
              <span>
                Mã bảo hành: <strong>WR-2024-0012</strong>
              </span>
              <span>
                Serial: <strong>G4080S-VN4521</strong>
              </span>
              <span>
                Hết hạn: <strong>01/08/2026</strong>
              </span>
            </div>
          </div>
          <div
            className="item-action"
            style={{ flexDirection: "row", alignItems: "center", gap: "20px" }}
          >
            <span className="item-tag tag-light-green">Còn bảo hành</span>
            <button className="btn-outline">YÊU CẦU BẢO HÀNH</button>
          </div>
        </div>
        <div className="list-item">
          <div className="item-info">
            <div className="item-title bold">AMD RYZEN 9 7900X</div>
            <div className="item-meta">
              <span>
                Mã bảo hành: <strong>WR-2024-0013</strong>
              </span>
              <span>
                Serial: <strong>RZ00-7900X-VN001</strong>
              </span>
              <span>
                Hết hạn: <strong>15/07/2025</strong>
              </span>
            </div>
          </div>
          <div
            className="item-action"
            style={{ flexDirection: "row", alignItems: "center", gap: "20px" }}
          >
            <span className="item-tag tag-light-green">Còn bảo hành</span>
            <button className="btn-outline">YÊU CẦU BẢO HÀNH</button>
          </div>
        </div>
        <div className="list-item">
          <div className="item-info">
            <div className="item-title bold">SAMSUNG 990 PRO NVME 2TB</div>
            <div className="item-meta">
              <span>
                Mã bảo hành: <strong>WR-2024-0014</strong>
              </span>
              <span>
                Serial: <strong>MZV9P2T0BAH-000</strong>
              </span>
              <span>
                Hết hạn: <strong>20/06/2027</strong>
              </span>
            </div>
          </div>
          <div
            className="item-action"
            style={{ flexDirection: "row", alignItems: "center", gap: "20px" }}
          >
            <span className="item-tag tag-light-green">Còn bảo hành</span>
            <button className="btn-outline">YÊU CẦU BẢO HÀNH</button>
          </div>
        </div>
      </div>
      <div className="list-footer text-only">
        <span className="list-footer-text">
          Để tra cứu bảo hành hoặc yêu cầu hỗ trợ, vui lòng liên hệ hotline{" "}
          <strong>1800 6018</strong> hoặc email{" "}
          <strong>support@reventu.com</strong>.
        </span>
      </div>
    </div>
  );

  return (
    <div className="profile-page">
      <Header />

      {/* Black User Banner */}
      <div className="profile-banner">
        <div className="container profile-banner-content">
          <div className="profile-banner-avatar" aria-hidden="true">
            <span className="profile-banner-initial">
              {(user.name?.trim().charAt(0) || user.email?.charAt(0) || 'U').toUpperCase()}
            </span>
          </div>
          <div className="profile-banner-info">
            <h2>{user.name}</h2>
            <p>{user.email}</p>
          </div>
        </div>
      </div>

      {/* Main Content */}
      <div className="container profile-container">
        {/* Sidebar */}
        <nav className="profile-sidebar" aria-label="Quản lý tài khoản">
          <div className="sidebar-header">QUẢN LÝ TÀI KHOẢN</div>
          <ul className="sidebar-menu">
            {accountTabs.map(([tab, name]) => (
              <li key={tab}>
                <Link to={`?tab=${tab}`} aria-current={activeTab === tab ? "page" : undefined}>{name}</Link>
              </li>
            ))}
          </ul>
        </nav>

        {/* Content Area */}
        <main className="profile-content">
          {activeTab === "profile" && renderProfileTab()}
          {activeTab === "orders" && renderOrdersTab()}
          {activeTab === "warranty" && renderWarrantyTab()}
        </main>
      </div>

      <Footer />
    </div>
  );
};

export default ProfilePage;
