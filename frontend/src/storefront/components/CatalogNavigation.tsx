import { useEffect, useId, useLayoutEffect, useMemo, useRef, useState, useSyncExternalStore } from 'react';
import { ArrowRight, ChevronDown, ChevronRight, Cpu, Laptop, LayoutGrid, Monitor, Mouse, X } from 'lucide-react';
import { Link } from 'react-router-dom';
import useCatalogOptions from '../hooks/useCatalogOptions';
import { categoryTreeIds, componentCategoryIds } from '../pages/catalogModel';
import './CatalogNavigation.css';

const groups = [
  { slug: 'linh-kien', title: 'Linh kiện PC', icon: Cpu },
  { slug: 'phu-kien', title: 'Phụ kiện', icon: Mouse },
  { slug: 'man-hinh', title: 'Màn hình', icon: Monitor },
  { slug: 'laptop', title: 'Laptop', icon: Laptop },
];

const desktopQuery = '(min-width: 993px) and (min-height: 560px)';
const isDesktop = () => window.matchMedia(desktopQuery).matches;
const isServerDesktop = () => false;

function subscribeToViewport(listener) {
  const media = window.matchMedia(desktopQuery);
  media.addEventListener('change', listener);
  return () => media.removeEventListener('change', listener);
}

const categoryUrl = slug => `/category/${encodeURIComponent(slug)}`;

function buildCategoryTree(items) {
  const ids = new Set(items.map(item => String(item.id)));
  const byParent = new Map();
  for (const item of items) {
    const parent = String(item.danhMucChaId);
    if (!byParent.has(parent)) byParent.set(parent, []);
    byParent.get(parent).push(item);
  }

  const visited = new Set();
  const branch = item => {
    const id = String(item.id);
    if (visited.has(id)) return null;
    visited.add(id);
    return { item, children: (byParent.get(id) || []).map(branch).filter(Boolean) };
  };
  const roots = items.filter(item => !ids.has(String(item.danhMucChaId)));
  return [...roots, ...items].map(branch).filter(Boolean);
}

function getCatalogGroups(categories) {
  const componentIds = componentCategoryIds(categories);
  return groups.flatMap(group => {
    const root = categories.find(category => category.duongDanUrl === group.slug)
      ?? (group.slug === 'phu-kien' ? categories.find(category => category.duongDanUrl === 'gaming-gear') : null);
    if (group.slug !== 'linh-kien' && !root) return [];
    const ids = root ? categoryTreeIds(categories, root.id) : componentIds;
    const items = categories.filter(category => ids.has(Number(category.id))
      && Number(category.id) !== Number(root?.id)
      && category.duongDanUrl !== 'danh-muc');
    return [{
      ...group,
      title: root?.tenDanhMuc || group.title,
      url: categoryUrl(root?.duongDanUrl || group.slug),
      tree: buildCategoryTree(items),
    }];
  });
}

function CategoryBranch({ node, onNavigate }) {
  const { item, children } = node;
  return (
    <li>
      <Link to={categoryUrl(item.duongDanUrl)} onClick={onNavigate}>{item.tenDanhMuc}</Link>
      {children.length > 0 && <ul className="catalog-subcategories">
        {children.map(child => <CategoryBranch key={child.item.id} node={child} onNavigate={onNavigate} />)}
      </ul>}
    </li>
  );
}

export default function CatalogNavigation() {
  const { categories, loading, error } = useCatalogOptions();
  const catalogGroups = useMemo(() => getCatalogGroups(categories), [categories]);
  const desktop = useSyncExternalStore(subscribeToViewport, isDesktop, isServerDesktop);
  const [openMode, setOpenMode] = useState(null);
  const [selectedSlug, setSelectedSlug] = useState(null);
  const root = useRef(null);
  const trigger = useRef(null);
  const panel = useRef(null);
  const closeTimer = useRef(null);
  const panelId = useId();
  const open = openMode !== null;
  const activeSlug = selectedSlug ?? (desktop ? catalogGroups[0].slug : null);
  const close = () => setOpenMode(null);

  useEffect(() => {
    if (!open) return undefined;
    const closeOutside = event => {
      if (!root.current?.contains(event.target)) setOpenMode(null);
    };
    const closeOnEscape = event => {
      if (event.key !== 'Escape' || event.defaultPrevented) return;
      event.preventDefault();
      setOpenMode(null);
      if (root.current?.contains(document.activeElement)) trigger.current?.focus();
    };
    document.addEventListener('pointerdown', closeOutside);
    document.addEventListener('keydown', closeOnEscape);
    return () => {
      window.clearTimeout(closeTimer.current);
      document.removeEventListener('pointerdown', closeOutside);
      document.removeEventListener('keydown', closeOnEscape);
    };
  }, [open]);

  useLayoutEffect(() => {
    if (!open || !desktop) return undefined;
    const element = panel.current;
    const updateHeight = () => {
      const spaceBelow = window.innerHeight - element.getBoundingClientRect().top - 12;
      element.style.setProperty('--catalog-available-height', `${Math.max(0, spaceBelow)}px`);
    };
    updateHeight();
    const observer = new ResizeObserver(updateHeight);
    observer.observe(root.current.closest('.header') ?? root.current);
    window.addEventListener('resize', updateHeight);
    return () => {
      observer.disconnect();
      window.removeEventListener('resize', updateHeight);
    };
  }, [open, desktop]);

  function closeAndFocusTrigger() {
    close();
    trigger.current?.focus();
  }

  function openOnHover(event) {
    if (!desktop || event.pointerType !== 'mouse') return;
    window.clearTimeout(closeTimer.current);
    if (!open) {
      setSelectedSlug(null);
      setOpenMode('hover');
    }
  }

  function closeAfterHover(event) {
    if (openMode !== 'hover' || event.pointerType !== 'mouse') return;
    // Let the pointer cross the navigation bar diagonally into the wider panel.
    closeTimer.current = window.setTimeout(() => {
      if (!panel.current?.contains(document.activeElement)) {
        setOpenMode(mode => mode === 'hover' ? null : mode);
      }
    }, 280);
  }

  function toggleCatalog() {
    if (!open) setSelectedSlug(null);
    setOpenMode(openMode === 'explicit' ? null : 'explicit');
  }

  const feedback = loading
    ? <p className="catalog-feedback" role="status">Đang tải danh mục…</p>
    : error ? <p className="catalog-feedback" role="alert">Chưa tải được danh mục.</p> : null;

  return (
    <li ref={root} className="catalog-navigation" onPointerEnter={openOnHover} onPointerLeave={closeAfterHover}
      onBlur={event => {
        if (event.relatedTarget && !event.currentTarget.contains(event.relatedTarget)) close();
      }}>
      <button ref={trigger} className="catalog-trigger" type="button" aria-controls={panelId} aria-expanded={open}
        onClick={toggleCatalog}>
        <LayoutGrid size={18} aria-hidden="true" />
        <span>Danh mục</span>
        <ChevronDown size={14} aria-hidden="true" />
      </button>
      <div ref={panel} id={panelId} className="catalog-panel" hidden={!open}>
        <div className="catalog-mobile-heading">
          <strong>Danh mục sản phẩm</strong>
          <button type="button" aria-label="Đóng danh mục" onClick={closeAndFocusTrigger}>
            <X size={20} aria-hidden="true" />
          </button>
        </div>
        <ul className="catalog-groups">
          {catalogGroups.map(({ slug, title, url, tree, icon: Icon }) => {
            const active = slug === activeSlug;
            const groupId = `${panelId}-${slug}`;
            return (
              <li key={slug}>
                <button id={`${groupId}-trigger`} type="button" className="catalog-group-trigger"
                  aria-controls={groupId} aria-expanded={active}
                  onPointerEnter={event => {
                    if (desktop && event.pointerType === 'mouse' && !document.activeElement?.closest('.catalog-group-detail')) {
                      setSelectedSlug(slug);
                    }
                  }}
                  onClick={() => setSelectedSlug(!desktop && active ? null : slug)}>
                  <Icon size={19} aria-hidden="true" />
                  <span>{title}</span>
                  <ChevronRight size={15} aria-hidden="true" />
                </button>
                <section id={groupId} className="catalog-group-detail" aria-labelledby={`${groupId}-trigger`} hidden={!active}>
                  <div className="catalog-group-heading">
                    <h2>{title}</h2>
                    <Link to={url} onClick={close} aria-label={`Xem tất cả ${title}`}>
                      Xem tất cả <ArrowRight size={15} aria-hidden="true" />
                    </Link>
                  </div>
                  {tree.length > 0 ? <ul className="catalog-category-links">
                    {tree.map(node => <CategoryBranch key={node.item.id} node={node} onNavigate={close} />)}
                  </ul> : feedback || <p className="catalog-feedback">Chưa có danh mục con.</p>}
                </section>
              </li>
            );
          })}
        </ul>
        {!activeSlug && feedback}
      </div>
    </li>
  );
}
