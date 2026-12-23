import { useEffect, useRef } from 'react';
import { Link } from 'react-router-dom';
import useCatalogOptions from '../hooks/useCatalogOptions';
import { brandLogoUrl } from './brandLogo';
import './CategoryBar.css';

export default function CategoryBar() {
  const { brands, loading, error } = useCatalogOptions();
  const viewport = useRef(null);

  useEffect(() => {
    const element = viewport.current;
    if (!element || !brands.length) return;

    const view = element.ownerDocument.defaultView;
    const loopWidth = () => element.scrollWidth / 3;
    const wrap = (pos) => {
      const span = loopWidth();
      if (!span) return pos;
      let next = pos;
      while (next >= span * 2) next -= span;
      while (next < span * 0.5) next += span;
      return next;
    };

    const initialSpan = loopWidth();
    if (initialSpan > 0) element.scrollLeft = initialSpan;

    let frame = 0;
    let position = element.scrollLeft;
    let target = position;
    let wheelActive = false;
    let lastTime = view.performance.now();
    const reducedMotion = view.matchMedia('(prefers-reduced-motion: reduce)').matches;

    const tick = (time) => {
      const dt = Math.min(48, Math.max(0, time - lastTime));
      lastTime = time;

      if (wheelActive) {
        position += (target - position) * (1 - Math.exp(-dt / 45));
        if (Math.abs(target - position) < 0.5) {
          position = target;
          wheelActive = false;
        }
      }

      const wrapped = wrap(position);
      if (wrapped !== position) {
        const shift = wrapped - position;
        position = wrapped;
        target += shift;
      }
      element.scrollLeft = position;
      frame = wheelActive ? view.requestAnimationFrame(tick) : 0;
    };

    const onWheel = (event) => {
      if (event.ctrlKey) return;
      event.preventDefault();
      const unit = event.deltaMode === 1 ? 16 : event.deltaMode === 2 ? element.clientWidth : 1;
      const horizontal = Math.abs(event.deltaX) > Math.abs(event.deltaY);
      const delta = (horizontal ? event.deltaX : event.deltaY * 2) * unit;
      if (!delta) return;
      if (!wheelActive) target = position = element.scrollLeft;
      wheelActive = true;
      target += delta;
      if (reducedMotion) {
        wheelActive = false;
        position = target = wrap(target);
        element.scrollLeft = position;
      } else if (!frame) {
        lastTime = view.performance.now();
        frame = view.requestAnimationFrame(tick);
      }
    };

    const onScroll = () => {
      if (wheelActive) return;
      const current = element.scrollLeft;
      const wrapped = wrap(current);
      if (Math.abs(wrapped - current) > 1) {
        element.scrollLeft = position = target = wrapped;
      } else {
        position = target = current;
      }
    };

    element.addEventListener('wheel', onWheel, { passive: false });
    element.addEventListener('scroll', onScroll, { passive: true });

    return () => {
      view.cancelAnimationFrame(frame);
      element.removeEventListener('wheel', onWheel);
      element.removeEventListener('scroll', onScroll);
    };
  }, [brands, loading, error]);

  const loopedBrands = brands.length
    ? [0, 1, 2].flatMap((copy) => brands.map((brand) => ({ brand, copy })))
    : [];

  return <div className="category-bar"><div className="container brands-container">
    {loading ? <p role="status">Đang tải thương hiệu...</p> : error ? <p role="alert">{error}</p> : <div ref={viewport} className="brands-list" role="region" aria-label="Thương hiệu — dùng con lăn chuột hoặc vuốt để cuộn ngang vô hạn" tabIndex={0}>
      {loopedBrands.map(({ brand, copy }) => <Link key={`${copy}-${brand.id}`} to={`/search?thuong_hieu_id=${brand.id}`} className="brand-item" aria-label={copy === 0 ? brand.tenThuongHieu : undefined} aria-hidden={copy !== 0 ? 'true' : undefined} tabIndex={copy !== 0 ? -1 : undefined}>
        {brand.logo && <img src={brandLogoUrl(brand.logo)} alt="" className="brand-logo" loading="lazy" decoding="async" onError={event => {
          const image = event.currentTarget;
          if (image.dataset.original) image.hidden = true;
          else { image.dataset.original = 'true'; image.src = brand.logo; }
        }} />}
        <span className="brand-name">{brand.tenThuongHieu}</span>
      </Link>)}
    </div>}
  </div></div>;
}
