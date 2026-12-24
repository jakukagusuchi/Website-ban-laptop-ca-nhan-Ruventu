import { Link } from "react-router-dom";
import React from 'react';
import './ConsultationBanner.css';

const ConsultationBanner = () => {
  return (
    <section className="consultation-banner">
      <div className="container consultation-content">
        <div className="consultation-text">
          <p className="consultation-subtitle">DỊCH VỤ MIỄN PHÍ</p>
          <h2 className="consultation-title">
            LAPTOP VĂN PHÒNG <br />
            <span className="text-red">VÀ HỌC TẬP</span>
          </h2>
          <p className="consultation-desc">
            Đội ngũ kỹ thuật viên Ruventu tư vấn cấu hình theo nhu cầu và ngân sách của bạn.
          </p>
        </div>
        <div className="consultation-actions">
          <Link className="consultation-button consultation-button--primary" to="/category/laptop-van-phong-hoc-tap">XEM LAPTOP VĂN PHÒNG</Link>
          <a className="consultation-button consultation-button--phone" href="tel:19009999">GỌI 1900 9999</a>
        </div>
      </div>
    </section>
  );
};

export default ConsultationBanner;
