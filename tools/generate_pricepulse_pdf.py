from pathlib import Path
import re
import textwrap


PAGE_W = 595.28
PAGE_H = 841.89
MARGIN = 42


def esc(text):
    text = str(text)
    text = text.encode("latin-1", "replace").decode("latin-1")
    return text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")


def rgb(hex_color):
    h = hex_color.strip("#")
    return tuple(int(h[i:i + 2], 16) / 255 for i in (0, 2, 4))


class Canvas:
    def __init__(self):
        self.ops = []

    def raw(self, op):
        self.ops.append(op)

    def color_fill(self, color):
        r, g, b = rgb(color)
        self.raw(f"{r:.3f} {g:.3f} {b:.3f} rg")

    def color_stroke(self, color):
        r, g, b = rgb(color)
        self.raw(f"{r:.3f} {g:.3f} {b:.3f} RG")

    def rect(self, x, y, w, h, fill=None, stroke=None, line_width=0.7):
        if fill:
            self.color_fill(fill)
            self.raw(f"{x:.2f} {y:.2f} {w:.2f} {h:.2f} re f")
        if stroke:
            self.color_stroke(stroke)
            self.raw(f"{line_width:.2f} w")
            self.raw(f"{x:.2f} {y:.2f} {w:.2f} {h:.2f} re S")

    def line(self, x1, y1, x2, y2, color="#7C3AED", width=0.8):
        self.color_stroke(color)
        self.raw(f"{width:.2f} w")
        self.raw(f"{x1:.2f} {y1:.2f} m {x2:.2f} {y2:.2f} l S")

    def text(self, x, y, text, size=9, font="F1", color="#111827"):
        self.color_fill(color)
        self.raw(f"BT /{font} {size:.2f} Tf 1 0 0 1 {x:.2f} {y:.2f} Tm ({esc(text)}) Tj ET")

    def wrap_text(self, x, y, width, text, size=8.8, font="F1", color="#111827", leading=None, max_lines=None):
        if leading is None:
            leading = size + 3
        avg = 0.50 if font != "F3" else 0.58
        chars = max(18, int(width / (size * avg)))
        lines = []
        for para in str(text).split("\n"):
            if not para.strip():
                lines.append("")
            else:
                lines.extend(textwrap.wrap(para, width=chars, break_long_words=False))
        if max_lines:
            lines = lines[:max_lines]
        for line in lines:
            self.text(x, y, line, size=size, font=font, color=color)
            y -= leading
        return y

    def codebox(self, x, y_top, w, lines, title=None):
        line_h = 8.8
        title_h = 13 if title else 0
        h = 12 + title_h + len(lines) * line_h
        self.rect(x, y_top - h, w, h, fill="#F8FAFC", stroke="#CBD5E1", line_width=0.55)
        if title:
            self.rect(x, y_top - title_h, w, title_h, fill="#EEF2FF", stroke=None)
            self.text(x + 7, y_top - 9.5, title, size=6.9, font="F2", color="#4338CA")
        yy = y_top - title_h - 10
        for line in lines:
            if len(line) > 84:
                line = line[:81] + "..."
            self.text(x + 7, yy, line, size=6.8, font="F3", color="#0F172A")
            yy -= line_h
        return y_top - h - 10


class PDF:
    def __init__(self):
        self.pages = []

    def add_page(self, canvas):
        self.pages.append("\n".join(canvas.ops))

    def save(self, path):
        objects = []

        def add(obj):
            objects.append(obj)
            return len(objects)

        catalog_id = add("<< /Type /Catalog /Pages 2 0 R >>")
        pages_id = add("")
        font_helv = add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>")
        font_bold = add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>")
        font_cour = add("<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>")

        page_ids = []
        for content in self.pages:
            stream = content.encode("latin-1", "replace")
            content_id = add(f"<< /Length {len(stream)} >>\nstream\n{content}\nendstream")
            page_id = add(
                "<< /Type /Page /Parent 2 0 R "
                f"/MediaBox [0 0 {PAGE_W:.2f} {PAGE_H:.2f}] "
                f"/Resources << /Font << /F1 {font_helv} 0 R /F2 {font_bold} 0 R /F3 {font_cour} 0 R >> >> "
                f"/Contents {content_id} 0 R >>"
            )
            page_ids.append(page_id)

        kids = " ".join(f"{pid} 0 R" for pid in page_ids)
        objects[pages_id - 1] = f"<< /Type /Pages /Kids [{kids}] /Count {len(page_ids)} >>"
        objects[catalog_id - 1] = "<< /Type /Catalog /Pages 2 0 R >>"

        out = ["%PDF-1.4\n%\xE2\xE3\xCF\xD3\n"]
        offsets = [0]
        current = len(out[0].encode("latin-1"))
        for i, obj in enumerate(objects, start=1):
            offsets.append(current)
            chunk = f"{i} 0 obj\n{obj}\nendobj\n"
            out.append(chunk)
            current += len(chunk.encode("latin-1", "replace"))

        xref_start = current
        xref = [f"xref\n0 {len(objects) + 1}\n", "0000000000 65535 f \n"]
        for off in offsets[1:]:
            xref.append(f"{off:010d} 00000 n \n")
        trailer = (
            "trailer\n"
            f"<< /Size {len(objects) + 1} /Root 1 0 R >>\n"
            "startxref\n"
            f"{xref_start}\n"
            "%%EOF\n"
        )
        data = "".join(out + xref + [trailer]).encode("latin-1", "replace")
        Path(path).write_bytes(data)


def header(c, page_no):
    c.rect(0, PAGE_H - 66, PAGE_W, 66, fill="#1F2937")
    c.rect(0, PAGE_H - 70, PAGE_W, 4, fill="#7C3AED")
    c.text(MARGIN, PAGE_H - 30, "PricePulse: Smart Price Tracker", size=17, font="F2", color="#FFFFFF")
    c.text(MARGIN, PAGE_H - 49, "CSE215L Project Report | Nazmul Karim Abir", size=8.4, color="#DDD6FE")
    c.text(PAGE_W - 72, PAGE_H - 43, f"Page {page_no}", size=8.5, font="F2", color="#FFFFFF")


def section(c, y, title):
    c.text(MARGIN, y, title.upper(), size=9.6, font="F2", color="#4C1D95")
    c.line(MARGIN, y - 5, PAGE_W - MARGIN, y - 5, color="#C4B5FD", width=0.55)
    return y - 17


def table(c, x, y_top, col_widths, headers, rows, size=7.0, header_fill="#EDE9FE"):
    line_h = size + 2.2
    pad = 5
    total_w = sum(col_widths)
    rows_with_header = [headers] + rows
    yy = y_top
    for r, row in enumerate(rows_with_header):
        wrapped = []
        max_lines = 1
        for i, cell in enumerate(row):
            chars = max(8, int((col_widths[i] - 2 * pad) / (size * 0.50)))
            parts = textwrap.wrap(str(cell), width=chars, break_long_words=False) or [""]
            wrapped.append(parts)
            max_lines = max(max_lines, len(parts))
        row_h = max(17, max_lines * line_h + 8)
        fill = header_fill if r == 0 else ("#FFFFFF" if r % 2 else "#F8FAFC")
        c.rect(x, yy - row_h, total_w, row_h, fill=fill, stroke="#CBD5E1", line_width=0.45)
        xx = x
        for i, parts in enumerate(wrapped):
            if i > 0:
                c.line(xx, yy, xx, yy - row_h, color="#CBD5E1", width=0.45)
            ty = yy - 11
            for part in parts:
                c.text(xx + pad, ty, part, size=size, font="F2" if r == 0 else "F1", color="#1E1B4B" if r == 0 else "#111827")
                ty -= line_h
            xx += col_widths[i]
        yy -= row_h
    return yy - 10


def class_box(c, x, y_top, w, h, title, lines, accent="#7C3AED"):
    c.rect(x, y_top - h, w, h, fill="#FFFFFF", stroke=accent, line_width=0.75)
    c.rect(x, y_top - 18, w, 18, fill="#F5F3FF")
    c.text(x + 6, y_top - 12, title, size=7.2, font="F2", color="#312E81")
    yy = y_top - 30
    for line in lines:
        c.text(x + 6, yy, line, size=5.7, color="#111827")
        yy -= 8


def draw_uml(c, y_top):
    c.text(MARGIN, y_top, "Class UML Diagram", size=9, font="F2", color="#111827")
    top = y_top - 15
    product_x = 222
    class_box(c, product_x, top, 150, 72, "Product", [
        "- title, price, siteName",
        "+ getEffectivePrice()",
        "+ getProductType()",
        "+ computeDealScore()"
    ])
    class_box(c, 64, top - 112, 132, 58, "LaptopProduct", [
        "- processor, ram",
        "+ getProductType()",
        "+ getFormattedSummary()"
    ])
    class_box(c, 232, top - 112, 132, 58, "PhoneProduct", [
        "- screenSize, battery",
        "+ getProductType()",
        "+ getFormattedSummary()"
    ])
    class_box(c, 400, top - 112, 132, 58, "BookProduct", [
        "- author, isbn",
        "+ getProductType()",
        "+ getFormattedSummary()"
    ])
    for sx in (130, 298, 466):
        c.line(sx, top - 112, product_x + 75, top - 72, color="#7C3AED", width=0.65)
    c.text(255, top - 96, "extends", size=6, color="#6B21A8")

    class_box(c, 52, top - 205, 150, 66, "ApiService <<interface>>", [
        "+ searchProducts(query)"
    ], accent="#059669")
    class_box(c, 228, top - 205, 138, 66, "MockApiService", [
        "implements ApiService",
        "+ searchProducts(query)"
    ], accent="#059669")
    class_box(c, 392, top - 205, 150, 66, "ApifyApiService", [
        "implements ApiService",
        "+ searchProducts(query)"
    ], accent="#059669")
    c.line(228, top - 172, 202, top - 172, color="#059669", width=0.65)
    c.line(392, top - 172, 202, top - 172, color="#059669", width=0.65)

    class_box(c, 52, top - 295, 150, 66, "User", [
        "- username, password",
        "- searchCount",
        "+ getLoyaltyTier()"
    ], accent="#2563EB")
    class_box(c, 228, top - 295, 138, 66, "AuthService", [
        "+ login(...)",
        "+ register(...)",
        "+ updateUser(...)"
    ], accent="#2563EB")
    class_box(c, 392, top - 295, 150, 66, "PriceAnalysisService", [
        "+ findBestPrice(...)",
        "+ rankByDealScore(...)",
        "+ averagePriceBySite(...)"
    ], accent="#2563EB")
    c.line(228, top - 262, 202, top - 262, color="#2563EB", width=0.65)
    c.line(392, top - 262, 372, top - 262, color="#2563EB", width=0.65)
    return top - 315


def page1(pdf):
    c = Canvas()
    header(c, 1)
    y = PAGE_H - 92
    y = section(c, y, "Objective")
    objective = (
        "PricePulse is a JavaFX based smart price tracker that helps users search products, "
        "compare prices, identify best deals, and keep search history. The project demonstrates "
        "core CSE215L OOP concepts including inheritance, encapsulation, abstraction through an "
        "interface, method overloading, method overriding, exception handling, file storage, and GUI design."
    )
    y = c.wrap_text(MARGIN, y, PAGE_W - 2 * MARGIN, objective, size=8.6, leading=11.2) - 6

    y = section(c, y, "Tools / Framework Used")
    rows = [
        ["Java 21", "Main programming language"],
        ["JavaFX 21", "Graphical user interface"],
        ["Maven", "Project structure and dependency management"],
        ["Gson + JSON", "User data, history, and cached product storage"],
        ["Apify API / Mock API", "Product search and marketplace data source"],
        ["IntelliJ IDEA", "Development and testing environment"],
    ]
    y = table(c, MARGIN, y + 4, [125, 386], ["Tool", "Purpose"], rows, size=7.1) - 1

    y = section(c, y, "Methodology")
    method = (
        "The system follows a modular package structure. The models package contains Product, User, "
        "SearchHistoryEntry, and the product subclasses. The services package handles authentication, "
        "API searching, caching, price analysis, loyalty calculation, and history management. The ui "
        "package builds the JavaFX screens, while exceptions and utils keep validation and file handling reusable."
    )
    y = c.wrap_text(MARGIN, y, PAGE_W - 2 * MARGIN, method, size=8.3, leading=10.8) - 7

    y = section(c, y, "UML Diagram")
    draw_uml(c, y + 2)
    pdf.add_page(c)


def page2(pdf):
    c = Canvas()
    header(c, 2)
    y = PAGE_H - 92
    y = section(c, y, "Functions / Features")
    rows = [
        ["Login and Signup", "Creates accounts, validates credentials, and stores passwords as SHA-256 hashes."],
        ["Product Search", "Searches laptops, phones, books, and related products by keyword and specifications."],
        ["Price Comparison", "Finds the lowest in-stock effective price and ranks products by deal score."],
        ["Deal Labels", "Marks products as HOT DEAL, GOOD DEAL, FAIR DEAL, REGULAR, or BEST PRICE."],
        ["Loyalty Discount", "Calculates discount tiers from user search count and applies loyalty pricing."],
        ["History and Cache", "Stores previous searches and cached product lists in JSON files."],
        ["Product Details", "Shows subclass-specific details for laptop, phone, and book products."],
        ["Exception Handling", "Uses custom exceptions for invalid login, invalid search, API, and JSON problems."],
    ]
    y = table(c, MARGIN, y + 4, [125, 386], ["Feature", "Brief Description"], rows, size=6.8) - 1

    y = section(c, y, "Snippets of Console Running the Project")
    console = [
        "$ mvn javafx:run",
        "[INFO] Building PricePulse 1.0-SNAPSHOT",
        "[INFO] Launching com.pricepulse.MainApp",
        "PricePulse - Smart Price Tracker",
        "Login screen loaded successfully.",
        "Search completed; results saved in data/history.json."
    ]
    y = c.codebox(MARGIN, y + 2, PAGE_W - 2 * MARGIN, console, title="Sample run output") - 1

    y = section(c, y, "Major Function Code Snippets")
    code1 = [
        "public Optional<Product> findBestPrice(List<Product> products) {",
        "    if (products == null || products.isEmpty()) return Optional.empty();",
        "    return products.stream()",
        "            .filter(Product::isInStock)",
        "            .min(Comparator.comparingDouble(Product::getEffectivePrice));",
        "}"
    ]
    y = c.codebox(MARGIN, y + 2, PAGE_W - 2 * MARGIN, code1, title="PriceAnalysisService - best price calculation")
    code2 = [
        "public double computeDealScore() {",
        "    double discScore = Math.min(getDiscountPercent() * 2.5, 50.0);",
        "    double ratingScore = (rating / 5.0) * 30.0;",
        "    double availScore = isInStock() ? 20.0 : 0.0;",
        "    return Math.min(discScore + ratingScore + availScore, 100.0);",
        "}"
    ]
    y = c.codebox(MARGIN, y, PAGE_W - 2 * MARGIN, code2, title="Product - deal score calculation")
    code3 = [
        "@Override",
        "public String getProductType() {",
        "    return \"Laptop\";",
        "}",
        "",
        "public boolean register(String username, String password) {",
        "    return registerCore(username, password, null, null);",
        "}"
    ]
    c.codebox(MARGIN, y, PAGE_W - 2 * MARGIN, code3, title="Overriding and overloading examples")
    pdf.add_page(c)


def page3(pdf):
    c = Canvas()
    header(c, 3)
    y = PAGE_H - 92
    y = section(c, y, "OOP Requirement Coverage")
    rows = [
        ["Superclass + 3 subclasses", "Product is the superclass; LaptopProduct, PhoneProduct, and BookProduct extend it."],
        ["Packages", "models, services, ui, exceptions, utils, and config packages are used."],
        ["Encapsulation", "Fields are private and accessed through controlled getters, setters, and service methods."],
        ["Overloading", "AuthService.register() and HistoryService.addEntry() have multiple signatures."],
        ["Overriding", "Product subclasses override getProductType(), getFormattedSummary(), and toString()."],
        ["Interface abstraction", "ApiService is implemented by MockApiService and ApifyApiService."],
        ["Custom exception", "InvalidLoginException, InvalidSearchException, ApiRequestException, and JsonDataException."],
        ["File storage", "users.json, history.json, and data/cache/*.json store persistent data."],
        ["JavaFX UI", "Login, signup, dashboard, table view, charts, and product details panels are built in JavaFX."],
    ]
    y = table(c, MARGIN, y + 4, [150, 361], ["Requirement", "Implementation in PricePulse"], rows, size=6.7) - 2

    y = section(c, y, "Uses and Limitations")
    uses = (
        "Uses: PricePulse can help customers or small business users compare products, find discounts, "
        "track previous searches, and understand loyalty based savings before making purchase decisions."
    )
    y = c.wrap_text(MARGIN, y, PAGE_W - 2 * MARGIN, uses, size=8.2, leading=10.7) - 2
    limits = (
        "Limitations: The project stores data in JSON files, which is suitable for a lab project but less suitable "
        "for large multi-user deployment. API based prices may change over time, and the system does not include "
        "online payment, full invoice printing, or a database server."
    )
    y = c.wrap_text(MARGIN, y, PAGE_W - 2 * MARGIN, limits, size=8.2, leading=10.7) - 7

    y = section(c, y, "Contribution")
    rows = [["Nazmul Karim Abir", "Project idea, OOP design, JavaFX UI, models, services, JSON storage, exceptions, testing, and report.", "100%"]]
    y = table(c, MARGIN, y + 4, [112, 342, 57], ["Name", "Work Done", "Contribution"], rows, size=6.8) - 2

    y = section(c, y, "Conclusion")
    conclusion = (
        "PricePulse successfully satisfies the CSE215L lab requirements by combining a practical JavaFX interface "
        "with strong object-oriented design. It includes a superclass with three subclasses, multiple packages, "
        "encapsulation, method overloading, method overriding, interface based abstraction, custom exception handling, "
        "and text file storage through JSON. The project improved my understanding of building a complete Java "
        "application that connects user interface, data handling, and business logic in one organized system."
    )
    y = c.wrap_text(MARGIN, y, PAGE_W - 2 * MARGIN, conclusion, size=8.2, leading=10.7)
    c.rect(MARGIN, 34, PAGE_W - 2 * MARGIN, 22, fill="#F5F3FF", stroke="#DDD6FE", line_width=0.45)
    c.text(MARGIN + 8, 42, "Submission note: attach application screenshots if the instructor asks for visual proof of running output.", size=7.3, color="#4C1D95")
    pdf.add_page(c)


def main():
    out = Path("PricePulse_CSE215L_Project_Report.pdf")
    pdf = PDF()
    page1(pdf)
    page2(pdf)
    page3(pdf)
    pdf.save(out)
    print(out.resolve())


if __name__ == "__main__":
    main()
