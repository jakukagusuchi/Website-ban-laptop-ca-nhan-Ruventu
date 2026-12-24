import { Link } from 'react-router-dom';
import { formatProductPrice } from '../../shared/services/productService';
import './HeroBanner.css';

const laptopPhoto = 'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?auto=format&fit=crop&q=80&w=1200';

export default function HeroBanner({ featured = [] }) {
  return (
    <section className="hero-section">
      <div className={`hero-grid${featured.length ? "" : " hero-grid--full"}`}>
        <div className="main-banner">
          <img src={laptopPhoto} alt="" className="banner-img" decoding="async" />
          <div className="banner-overlay"></div>
          <div className="banner-content">
            <h1 className="hero-title">LAPTOP <span className="text-red">RUVENTU</span></h1>
            <p className="hero-desc">Laptop cho học tập, làm việc chuyên sâu và chơi game.</p>
            <div className="hero-actions">
              <Link className="hero-button hero-button--primary" to="/category/laptop">XEM TẤT CẢ LAPTOP</Link>
              <Link className="hero-button hero-button--outline" to="/category/laptop-gaming">LAPTOP GAMING</Link>
            </div>
          </div>
        </div>

        {featured.length > 0 && <div className="side-banners">
          {featured.map(product => (
            <Link key={product.id} className="side-banner" to={`/product/${encodeURIComponent(product.id)}`}>
              <img src={product.image || laptopPhoto} alt="" className="banner-img" decoding="async" />
              <div className="banner-overlay"></div>
              <div className="banner-content small-content">
                <span className="small-label">LAPTOP NỔI BẬT</span>
                <h2 className="side-title">{product.title}</h2>
                <div className="side-banner-footer">
                  {product.priceValue > 0 && <p className="side-price">{formatProductPrice(product.priceValue)}</p>}
                  <span className="arrow-link">XEM &rarr;</span>
                </div>
              </div>
            </Link>
          ))}
        </div>}
      </div>
    </section>
  );
}
