import { useEffect, useMemo, useState } from "react";

import "./HomeScrollbar.css";

import Header from "../components/Header";
import HeroBanner from "../components/HeroBanner";
import InfoBar from "../components/InfoBar";
import CategoryBar from "../components/CategoryBar";
import ProductSection from "../components/ProductSection";
import ConsultationBanner from "../components/ConsultationBanner";
import Footer from "../components/Footer";

import { productService, toProductCard } from "../../shared/services/productService";
import { useCatalogRevision } from "../../shared/services/catalogChanges";
import { categoryTreeIds, inCatalogScope } from "./catalogModel";
import useCatalogOptions from '../hooks/useCatalogOptions';

const categoryTabs = items =>
  [...new Set(items.map(product => product.category).filter(Boolean))]
    .sort((a, b) => a.localeCompare(b, "vi"));

const brandTabs = items =>
  [...new Set(items.map(product => product.brand).filter(Boolean))]
    .sort((a, b) => a.localeCompare(b, "vi"));

const isGamingLaptop = product =>
  /(gaming|đồ họa|do hoa|workstation|rog|tuf|legion|loq|nitro|predator|victus|omen|katana|raider|stealth|creator|rtx)/i
    .test(`${product.category || ''} ${product.title || ''}`);

const isOfficeLaptop = product =>
  /(văn phòng|van phong|học tập|hoc tap|ultrabook|macbook|vivobook|zenbook|inspiron|thinkpad|ideapad|pavilion|probook|swift|modern|air)/i
    .test(`${product.category || ''} ${product.title || ''}`);

export default function Home({ selectedTabs = {}, onSelectTab }) {
  useEffect(() => {
    const root = document.documentElement;
    let timer;
    let nearEdge = false;
    let dragging = false;
    root.classList.add('home-scrollbar');

    function showScrollbar() {
      root.classList.add('home-scrollbar-visible');
      window.clearTimeout(timer);
      if (!nearEdge && !dragging) {
        timer = window.setTimeout(() => root.classList.remove('home-scrollbar-visible'), 1000);
      }
    }

    function onPointerMove(event) {
      if (event.pointerType !== 'mouse') return;
      const atEdge = event.clientX >= root.clientWidth - 10;
      if (atEdge === nearEdge) return;
      nearEdge = atEdge;
      showScrollbar();
    }

    function onPointerDown(event) {
      if (event.pointerType === 'mouse' && event.clientX >= root.clientWidth) {
        dragging = true;
        showScrollbar();
      }
    }

    function releasePointer() {
      dragging = false;
      nearEdge = false;
      showScrollbar();
    }

    window.addEventListener('scroll', showScrollbar, { passive: true });
    window.addEventListener('pointermove', onPointerMove);
    window.addEventListener('pointerdown', onPointerDown);
    window.addEventListener('pointerup', releasePointer);
    window.addEventListener('blur', releasePointer);
    return () => {
      window.clearTimeout(timer);
      root.classList.remove('home-scrollbar', 'home-scrollbar-visible');
      window.removeEventListener('scroll', showScrollbar);
      window.removeEventListener('pointermove', onPointerMove);
      window.removeEventListener('pointerdown', onPointerDown);
      window.removeEventListener('pointerup', releasePointer);
      window.removeEventListener('blur', releasePointer);
    };
  }, []);

  const catalogRevision = useCatalogRevision();
  const catalogOptions = useCatalogOptions();
  const [laptopSpecs, setLaptopSpecs] = useState({});
  const [{ products, loading, error }, setCatalog] = useState(() => {
    const cached = productService.getCachedAllProducts();
    return { products: cached || [], loading: !cached, error: '' };
  });

  useEffect(() => {
    let active = true;

    async function loadProducts() {
      try {
        const items = await productService.getAllProducts({ sort: "moi_nhat" });

        if (active) {
          setCatalog({ products: items, loading: false, error: '' });
        }
      } catch (reason) {
        if (active) {
          setCatalog({ products: [], loading: false, error: reason.response?.data?.message ||
              reason.message ||
              "Không tải được danh sách sản phẩm." });
        }
      }
    }

    loadProducts();

    return () => {
      active = false;
    };
  }, [catalogRevision]);

  const laptopProducts = useMemo(() => {
    const laptop = catalogOptions.categories.find(category => category.duongDanUrl === "laptop");
    const laptopIds = laptop ? categoryTreeIds(catalogOptions.categories, laptop.id) : null;
    return products.filter(product => laptopIds && product.categoryId != null
      ? product.loaiSanPham === "DON" && laptopIds.has(Number(product.categoryId))
      : inCatalogScope(product, "laptop"));
  }, [products, catalogOptions.categories]);

  useEffect(() => {
    const missing = laptopProducts.filter(product => !product.specs?.length);
    if (!missing.length) return;

    let active = true;
    Promise.allSettled(missing.map(async product => {
      const { data } = await productService.getProductDetail(product.id);
      const { specs } = toProductCard({ ...data, phienBanMacDinhId: product.defaultVariantId });
      return [product.id, { variantId: product.defaultVariantId, specs }];
    })).then(results => {
      if (active) {
        setLaptopSpecs(Object.fromEntries(results
          .filter(result => result.status === "fulfilled")
          .map(result => result.value)));
      }
    });
    return () => { active = false; };
  }, [laptopProducts]);

  const enrichedLaptopProducts = useMemo(
    () => laptopProducts.map(product => {
      const fallback = laptopSpecs[product.id];
      return !product.specs?.length && fallback && fallback.variantId === product.defaultVariantId
        ? { ...product, specs: fallback.specs }
        : product;
    }),
    [laptopProducts, laptopSpecs],
  );

  const officeLaptopProducts = useMemo(() => {
    const matched = enrichedLaptopProducts.filter(isOfficeLaptop);
    return matched.length ? matched : enrichedLaptopProducts;
  }, [enrichedLaptopProducts]);

  const gamingLaptopProducts = useMemo(() => {
    const matched = enrichedLaptopProducts.filter(isGamingLaptop);
    return matched.length ? matched : enrichedLaptopProducts;
  }, [enrichedLaptopProducts]);

  return (
    <div className="home-page">
      <Header />
      <HeroBanner />
      <InfoBar />
      <CategoryBar />

      <div id="laptop-noi-bat">
      {loading && (
        <div className="container home-catalog-status" role="status">
          Đang tải sản phẩm...
        </div>
      )}

      {error && (
        <div
          className="container home-catalog-status home-catalog-status--error"
          role="alert"
        >
          {error}
        </div>
      )}

      {!loading && !error && (
        <>
          <ProductSection
            title="LAPTOP NỔI BẬT"
            subtitle="Khám phá các mẫu laptop cá nhân chính hãng từ nhiều thương hiệu"
            linkText="XEM TẤT CẢ"
            linkUrl="/category/laptop"
            products={enrichedLaptopProducts}
            categories={brandTabs(enrichedLaptopProducts)}
            getCategory={product => product.brand}
            activeTab={selectedTabs.featuredLaptops}
            onTabChange={brand => onSelectTab?.('featuredLaptops', brand)}
          />

          <ProductSection
            id="laptop"
            title="LAPTOP VĂN PHÒNG & HỌC TẬP"
            subtitle="Mỏng nhẹ, pin bền — chọn cấu hình phù hợp với công việc & học tập"
            linkText="XEM TẤT CẢ"
            linkUrl="/category/laptop"
            products={officeLaptopProducts}
          />

          <ConsultationBanner />

          <ProductSection
            title="LAPTOP THEO DANH MỤC"
            subtitle="Đa dạng phân khúc laptop cá nhân chính hãng của tất cả các hãng"
            linkText="XEM TẤT CẢ"
            linkUrl="/category/laptop"
            products={enrichedLaptopProducts}
            activeTab={selectedTabs.laptopCategories}
            onTabChange={category => onSelectTab?.('laptopCategories', category)}
            categories={categoryTabs(enrichedLaptopProducts)}
          />

          <ProductSection
            title="LAPTOP GAMING & ĐỒ HỌA"
            subtitle="Hiệu năng mạnh mẽ cho thiết kế, lập trình và giải trí"
            linkText="XEM TẤT CẢ"
            linkUrl="/category/laptop"
            products={gamingLaptopProducts}
            activeTab={selectedTabs.gamingLaptops}
            onTabChange={brand => onSelectTab?.('gamingLaptops', brand)}
            categories={brandTabs(gamingLaptopProducts)}
            getCategory={product => product.brand}
            darkTheme
          />
        </>
      )}

      </div>
      <Footer />
    </div>
  );
}
