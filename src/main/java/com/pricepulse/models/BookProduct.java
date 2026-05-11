package com.pricepulse.models;

/**
 * BookProduct - Subclass of Product for book/publication products.
 *
 * OOP concepts demonstrated:
 *   - Inheritance    : extends Product, gets all 12 base fields for free
 *   - Encapsulation  : book-specific fields are private with getters/setters
 *   - Polymorphism   : overrides getProductType() and toString()
 *
 * Book-specific fields added on top of Product's base fields:
 *   author, isbn, publisher, edition, pages,
 *   language, format, publicationYear
 *
 * @author Nazmul Karim Abir - North South University (CSE 215)
 * @version 2.0.0
 */
public class BookProduct extends Product {

    // ─── Book-Specific Fields ─────────────────────────────────────────────────
    private String author;          // e.g. "Joshua Bloch"
    private String isbn;            // e.g. "978-0134685991" (10 or 13 digit)
    private String publisher;       // e.g. "Addison-Wesley"
    private String edition;         // e.g. "3rd Edition"
    private int    pages;           // e.g. 412
    private String language;        // e.g. "English"
    private String format;          // e.g. "Paperback", "Hardcover", "eBook"
    private int    publicationYear; // e.g. 2018

    // ─── Constructors ─────────────────────────────────────────────────────────

    /** Required by Gson for JSON deserialization from cache files. */
    public BookProduct() {
        super();
        setCategory("Book");
    }

    /**
     * Minimal constructor — only base Product fields + the two original
     * book fields (author, isbn).
     * Remaining book-specific fields can be set later via setters.
     * Used when API response has limited data.
     */
    public BookProduct(String title, double price, String currency, String productUrl,
                       double rating, double originalPrice, double discountedPrice,
                       double discountPercentage, String category, String brand,
                       String availability, String siteName,
                       String author, String isbn) {
        super(title, price, currency, productUrl, rating, originalPrice,
                discountedPrice, discountPercentage, category, brand,
                availability, siteName);
        this.author = author;
        this.isbn   = isbn;
    }

    /**
     * Full constructor — base fields + all book-specific fields.
     * Use this when complete book details are available from the API.
     */
    public BookProduct(String title, double price, String currency, String productUrl,
                       double rating, double originalPrice, double discountedPrice,
                       double discountPercentage, String category, String brand,
                       String availability, String siteName,
                       String author, String isbn,
                       String publisher, String edition, int pages,
                       String language, String format, int publicationYear) {
        super(title, price, currency, productUrl, rating, originalPrice,
                discountedPrice, discountPercentage, category, brand,
                availability, siteName);
        this.author          = author;
        this.isbn            = isbn;
        this.publisher       = publisher;
        this.edition         = edition;
        this.pages           = pages;
        this.language        = language;
        this.format          = format;
        this.publicationYear = publicationYear;
    }

    // =========================================================================
    //  OVERRIDDEN METHODS  (Polymorphism)
    // =========================================================================

    /**
     * Overrides Product.getProductType().
     * DashboardScreen's type column calls this — shows "Book" instead of
     * whatever string happens to be in the category field.
     */
    @Override
    public String getProductType() {
        return "Book";
    }

    /**
     * Returns a formatted multi-line summary of this book's details.
     * Used by ProductDetailsPanel to display full product information.
     */
    public String getFormattedSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("BOOK: ").append(getTitle()).append("\n");
        sb.append("Author   : ").append(nvl(author)).append("\n");
        sb.append("Price    : ").append(getFormattedPrice()).append("\n");

        if (getDiscountPercent() > 0)
            sb.append("Discount : ").append(String.format("%.1f%%", getDiscountPercent()))
                    .append(" OFF\n");

        sb.append("Deal     : ").append(getDealLabel()).append("\n");
        sb.append("Score    : ").append(String.format("%.0f / 100", computeDealScore()))
                .append("\n\n");

        sb.append("--- Details ---\n");
        sb.append("Publisher: ").append(nvl(publisher)).append("\n");
        sb.append("Edition  : ").append(nvl(edition)).append("\n");
        sb.append("Pages    : ").append(pages > 0 ? pages : "N/A").append("\n");
        sb.append("Language : ").append(nvl(language)).append("\n");
        sb.append("Format   : ").append(nvl(format)).append("\n");
        sb.append("Year     : ").append(publicationYear > 0 ? publicationYear : "N/A").append("\n");
        sb.append("ISBN     : ").append(nvl(isbn)).append("\n");

        sb.append("\nSource   : ").append(nvl(getSiteName())).append("\n");
        sb.append("In Stock : ").append(isInStock() ? "Yes" : "No");
        return sb.toString();
    }

    /**
     * Returns a one-line spec string for the table's type column tooltip.
     * Example: "Joshua Bloch | 3rd Edition | 412 pages | Paperback"
     */
    public String getSpecSummary() {
        return String.format("%s | %s | %s | %s",
                nvl(author),
                nvl(edition),
                pages > 0 ? pages + " pages" : "N/A",
                nvl(format));
    }

    @Override
    public String toString() {
        return String.format(
                "BookProduct{title='%s', price=%s, site='%s', " +
                        "author='%s', isbn='%s', deal='%s'}",
                getTitle(), getFormattedPrice(), getSiteName(),
                nvl(author), nvl(isbn), getDealLabel()
        );
    }

    // =========================================================================
    //  GETTERS & SETTERS
    // =========================================================================

    public String getAuthor()               { return author; }
    public void   setAuthor(String v)       { this.author = v; }

    public String getIsbn()                 { return isbn; }
    public void   setIsbn(String v)         { this.isbn = v; }

    public String getPublisher()            { return publisher; }
    public void   setPublisher(String v)    { this.publisher = v; }

    public String getEdition()              { return edition; }
    public void   setEdition(String v)      { this.edition = v; }

    public int    getPages()                { return pages; }
    public void   setPages(int v)           { this.pages = v; }

    public String getLanguage()             { return language; }
    public void   setLanguage(String v)     { this.language = v; }

    public String getFormat()               { return format; }
    public void   setFormat(String v)       { this.format = v; }

    public int    getPublicationYear()          { return publicationYear; }
    public void   setPublicationYear(int v)     { this.publicationYear = v; }

    // ─── Private helper ───────────────────────────────────────────────────────

    /** Returns "N/A" if the string is null or empty — keeps summaries clean. */
    private String nvl(String s) {
        return (s != null && !s.isBlank()) ? s : "N/A";
    }
}