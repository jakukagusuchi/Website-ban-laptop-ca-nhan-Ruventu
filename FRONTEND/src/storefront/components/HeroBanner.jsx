import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  STATIC_BANNERS_EVENT,
  STATIC_BANNERS_STORAGE_KEY,
  loadStaticBanners,
} from '../../shared/staticBanners';
import './HeroBanner.css';

function BannerWrapper({ linkUrl, className, ariaLabel, children }) {
  if (!linkUrl || linkUrl.startsWith('#')) {
    return (
      <a className={className} href={linkUrl || '#laptop-noi-bat'} aria-label={ariaLabel}>
        {children}
      </a>
    );
  }
  return (
    <Link className={className} to={linkUrl} aria-label={ariaLabel}>
      {children}
    </Link>
  );
}

const HeroBanner = () => {
  const [banners, setBanners] = useState(loadStaticBanners);

  useEffect(() => {
    const sync = () => setBanners(loadStaticBanners());
    const onStorage = (e) => {
      if (e.key === STATIC_BANNERS_STORAGE_KEY || e.key === null) sync();
    };
    window.addEventListener(STATIC_BANNERS_EVENT, sync);
    window.addEventListener('storage', onStorage);
    return () => {
      window.removeEventListener(STATIC_BANNERS_EVENT, sync);
      window.removeEventListener('storage', onStorage);
    };
  }, []);

  const heroMain = banners.find((b) => b.id === 'hero-main');
  const side1 = banners.find((b) => b.id === 'side-banner-1');
  const side2 = banners.find((b) => b.id === 'side-banner-2');

  return (
    <section className="hero-section">
      <div className="hero-grid">
        {heroMain?.active !== false && heroMain && (
          <div className="main-banner">
            <img
              src={heroMain.imageUrl}
              alt={heroMain.title || 'Laptop chính hãng'}
              className="banner-img"
              decoding="async"
            />
            <div className="banner-overlay"></div>
            <div className="banner-content">
              <div className="badge-container">
                <span className="badge new-badge">
                  <span className="play-icon">▶</span> NEW SEASON
                </span>
                {heroMain.badge && <span className="badge date-badge">{heroMain.badge}</span>}
              </div>
              <h1 className="hero-title">{heroMain.title}</h1>
              {heroMain.description && <p className="hero-desc">{heroMain.description}</p>}
              <div className="hero-actions">
                <a className="hero-button hero-button--primary" href="#laptop-noi-bat">
                  XEM LAPTOP NỔI BẬT
                </a>
                <Link
                  className="hero-button hero-button--outline"
                  to={heroMain.linkUrl && !heroMain.linkUrl.startsWith('#') ? heroMain.linkUrl : '/category/laptop'}
                >
                  TẤT CẢ LAPTOP
                </Link>
              </div>
            </div>
          </div>
        )}

        {(side1?.active !== false || side2?.active !== false) && (
          <div className="side-banners">
            {side1?.active !== false && side1 && (
              <BannerWrapper
                className="side-banner"
                linkUrl={side1.linkUrl}
                ariaLabel={`Xem ${side1.title}`}
              >
                <img
                  src={side1.imageUrl}
                  alt={side1.title || 'Banner phụ 1'}
                  className="banner-img"
                  decoding="async"
                />
                <div className="banner-content small-content">
                  {side1.badge && (
                    <div style={{ display: 'flex', marginBottom: '8px' }}>
                      <span className="small-label-badge">{side1.badge}</span>
                    </div>
                  )}
                  <h3 className="side-title">{side1.title}</h3>
                  <div className="side-banner-footer">
                    {side1.price && <p className="side-price">{side1.price}</p>}
                    <span className="arrow-link">XEM &rarr;</span>
                  </div>
                </div>
              </BannerWrapper>
            )}

            {side2?.active !== false && side2 && (
              <BannerWrapper
                className="side-banner"
                linkUrl={side2.linkUrl}
                ariaLabel={`Xem ${side2.title}`}
              >
                <div className="banner-red-stripe">⚡ KHUYẾN MÃI TUẦN NÀY</div>
                <img
                  src={side2.imageUrl}
                  alt={side2.title || 'Banner phụ 2'}
                  className="banner-img"
                  decoding="async"
                />
                <div className="banner-content small-content">
                  {side2.badge && <span className="small-label">{side2.badge}</span>}
                  <h3 className="side-title">{side2.title}</h3>
                  <div className="side-banner-footer">
                    {side2.price && <p className="side-price">{side2.price}</p>}
                    <span className="arrow-link">XEM &rarr;</span>
                  </div>
                </div>
              </BannerWrapper>
            )}
          </div>
        )}
      </div>
    </section>
  );
};

export default HeroBanner;
