package com.fashionstore.controller.store;

import com.fashionstore.config.CatalogDatabase;
import com.fashionstore.dao.StoreDAO;
import com.fashionstore.dto.BagLine;
import com.fashionstore.dto.StoreProduct;
import com.fashionstore.service.StoreBag;
import com.fashionstore.service.StoreService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

@WebServlet({"/store", "/store/product", "/store/bag"})
public class HomeServlet extends HttpServlet {
    private static final String VIEWS = "/WEB-INF/views/store/";
    private static final Map<String, String> TITLES = Map.of(
            "home", "Sản phẩm mới", "all", "Tất cả sản phẩm", "women", "Nữ", "men", "Nam",
            "best", "Bán chạy", "collections", "Bộ sưu tập", "mute", "Mute Collection", "bridal", "Bridal Collection");
    private final StoreDAO dao = new StoreDAO();
    private final StoreService store = new StoreService();

    private Map<Long, StoreProduct> load() throws ServletException {
        try {
            return CatalogDatabase.transaction(c -> {
                c.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
                return dao.list(c);
            });
        } catch (SQLException ex) {
            throw new ServletException("Không thể đọc Catalog", ex);
        }
    }

    private StoreBag bag(HttpSession session) {
        synchronized (session) {
            StoreBag bag = (StoreBag) session.getAttribute("mocBag");
            if (bag == null) {
                bag = new StoreBag();
                session.setAttribute("mocBag", bag);
            }
            return bag;
        }
    }

    private void prepareBag(HttpServletRequest req, StoreBag bag, Collection<StoreProduct> products) {
        List<BagLine> lines = bag.lines(products);
        BigDecimal total = BigDecimal.ZERO;
        int count = 0;
        for (BagLine line : lines) {
            total = total.add(line.getSubtotal());
            count += line.getQuantity();
        }
        req.setAttribute("lines", lines);
        req.setAttribute("count", count);
        req.setAttribute("total", total);
        req.setAttribute("csrf", bag.getToken());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        res.setHeader("Cache-Control", "no-store");
        Map<Long, StoreProduct> products = load();
        prepareBag(req, bag(req.getSession()), products.values());
        if ("/store/product".equals(req.getServletPath())) {
            StoreProduct p;
            try {
                p = products.get(Long.parseLong(req.getParameter("id")));
            } catch (NumberFormatException ex) {
                res.sendError(400);
                return;
            }
            if (p == null) {
                res.sendError(404);
                return;
            }
            for (StoreProduct.Colour colour : p.getColours()) {
                if (colour.getName().equals(req.getParameter("color"))) p.setPreview(colour);
            }
            req.setAttribute("product", p);
            req.setAttribute("title", p.getName());
            req.getRequestDispatcher(VIEWS + "product-detail.jsp").forward(req, res);
            return;
        }
        if ("/store/bag".equals(req.getServletPath())) {
            req.getRequestDispatcher(VIEWS + "bag.jsp").forward(req, res);
            return;
        }
        prepareList(req, products.values());
        req.getRequestDispatcher(VIEWS + "catalog.jsp").forward(req, res);
    }

    private void prepareList(HttpServletRequest req, Collection<StoreProduct> products) {
        String section = Objects.toString(req.getParameter("section"), "home");
        if (!TITLES.containsKey(section)) section = "all";
        Map<String,String> filters = new HashMap<>();
        boolean filtered = false;
        for (String key : List.of("q", "kind", "color", "size", "price", "sort")) {
            String value = Objects.toString(req.getParameter(key), "").strip();
            filters.put(key, value);
            if (!value.isEmpty()) filtered = true;
        }
        List<StoreProduct> best = store.best(products);
        if (best.isEmpty()) {
            req.setAttribute("suggestions", true);
            for (String code : List.of("caily-dress", "noah-pant", "moonlit-dress", "cecilia-skirt")) {
                for (StoreProduct p : products) if (code.equals(p.getCode())) best.add(p);
            }
        }
        Map<String, StoreProduct> covers = new LinkedHashMap<>();
        for (StoreProduct p : products) {
            String name = p.getCollectionName();
            if (!"Mute".equals(name) && !"Bridal".equals(name)) continue;
            if (!covers.containsKey(name) || "racer-jacket".equals(p.getCode()) || "ether-dress".equals(p.getCode()))
                covers.put(name, p);
        }
        List<StoreProduct> group = section.equals("best") ? best : store.group(products, section);
        Set<String> categories = new LinkedHashSet<>();
        Set<String> colors = new LinkedHashSet<>();
        Set<String> sizes = new LinkedHashSet<>();
        for (StoreProduct p : group) {
            categories.add(p.getCategory());
            for (StoreProduct.Colour color : p.getColours()) {
                colors.add(color.getName());
                for (StoreProduct.Variant v : color.getVariants()) sizes.add(v.getSize());
            }
        }
        List<StoreProduct> items = store.filter(group, filters);
        boolean home = section.equals("home");
        if (home && !filtered && items.size() > 4) items = items.subList(0, 4);
        String title = home && filtered ? "Sản phẩm" : TITLES.get(section);
        if (!filters.get("q").isEmpty()) title = "Kết quả cho “" + filters.get("q") + "”";
        req.setAttribute("title", title);
        req.setAttribute("section", section);
        req.setAttribute("home", home);
        req.setAttribute("showExtras", home && !filtered);
        req.setAttribute("filters", filters);
        req.setAttribute("categories", categories);
        req.setAttribute("colors", colors);
        req.setAttribute("sizes", sizes);
        req.setAttribute("items", items);
        req.setAttribute("covers", covers);
        req.setAttribute("best", best);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        if (!"/store/bag".equals(req.getServletPath())) {
            res.sendError(405);
            return;
        }
        req.setCharacterEncoding("UTF-8");
        res.setHeader("Cache-Control", "no-store");
        StoreBag bag = bag(req.getSession());
        if (!bag.getToken().equals(req.getParameter("csrf"))) {
            res.sendError(403);
            return;
        }
        Collection<StoreProduct> products = load().values();
        try {
            long id = Long.parseLong(req.getParameter("variantId"));
            bag.change(products, id, req.getParameter("action"));
        } catch (NumberFormatException ex) {
            res.sendError(400);
            return;
        } catch (IllegalArgumentException ex) {
            req.setAttribute("bagMessage", ex.getMessage());
            res.setStatus(409);
        }
        prepareBag(req, bag, products);
        req.getRequestDispatcher(VIEWS + "bag.jsp").forward(req, res);
    }
}
