package com.pricepulse.models;

/**
 * PhoneProduct - Subclass of Product for smartphone/mobile products.
 *
 * OOP concepts demonstrated:
 *   - Inheritance    : extends Product, gets all 12 base fields for free
 *   - Encapsulation  : phone-specific fields are private with getters/setters
 *   - Polymorphism   : overrides getProductType() and toString()
 *
 * Phone-specific fields added on top of Product's base fields:
 *   screenSize, batteryMah, processor, ram, storage,
 *   rearCamera, frontCamera, operatingSystem, has5G
 *
 * @author Nazmul Karim Abir - North South University (CSE 215)
 * @version 2.0.0
 */
public class PhoneProduct extends Product {

    // ─── Phone-Specific Fields ────────────────────────────────────────────────
    private String screenSize;      // e.g. "6.7 inch AMOLED 120Hz"
    private int    batteryMah;      // e.g. 5000 (milliamp-hours)
    private String processor;       // e.g. "Snapdragon 8 Gen 3"
    private String ram;             // e.g. "12GB LPDDR5"
    private String storage;         // e.g. "256GB UFS 3.1"
    private String rearCamera;      // e.g. "50MP + 12MP + 10MP"
    private String frontCamera;     // e.g. "12MP"
    private String operatingSystem; // e.g. "Android 14"
    private boolean has5G;          // true if 5G capable

    // ─── Constructors ─────────────────────────────────────────────────────────

    /** Required by Gson for JSON deserialization from cache files. */
    public PhoneProduct() {
        super();
        setCategory("Phone");
    }

    /**
     * Minimal constructor — only base Product fields + the two original
     * phone fields (screenSize, batteryMah).
     * Remaining phone-specific fields can be set later via setters.
     * Used when API response has limited data.
     */
    public PhoneProduct(String title, double price, String currency, String productUrl,
                        double rating, double originalPrice, double discountedPrice,
                        double discountPercentage, String category, String brand,
                        String availability, String siteName,
                        String screenSize, int batteryMah) {
        super(title, price, currency, productUrl, rating, originalPrice,
                discountedPrice, discountPercentage, category, brand,
                availability, siteName);
        this.screenSize = screenSize;
        this.batteryMah = batteryMah;
    }

    /**
     * Full constructor — base fields + all phone-specific fields.
     * Use this when complete phone specs are available from the API.
     */
    public PhoneProduct(String title, double price, String currency, String productUrl,
                        double rating, double originalPrice, double discountedPrice,
                        double discountPercentage, String category, String brand,
                        String availability, String siteName,
                        String screenSize, int batteryMah,
                        String processor, String ram, String storage,
                        String rearCamera, String frontCamera,
                        String operatingSystem, boolean has5G) {
        super(title, price, currency, productUrl, rating, originalPrice,
                discountedPrice, discountPercentage, category, brand,
                availability, siteName);
        this.screenSize      = screenSize;
        this.batteryMah      = batteryMah;
        this.processor       = processor;
        this.ram             = ram;
        this.storage         = storage;
        this.rearCamera      = rearCamera;
        this.frontCamera     = frontCamera;
        this.operatingSystem = operatingSystem;
        this.has5G           = has5G;
    }

    // =========================================================================
    //  OVERRIDDEN METHODS  (Polymorphism)
    // =========================================================================

    /**
     * Overrides Product.getProductType().
     * DashboardScreen's type column calls this — shows "Phone" instead of
     * whatever string happens to be in the category field.
     */
    @Override
    public String getProductType() {
        return "Phone";
    }

    /**
     * Returns a formatted multi-line summary of this phone's specs.
     * Used by ProductDetailsPanel to display full product information.
     */
    public String getFormattedSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("PHONE: ").append(getTitle()).append("\n");
        sb.append("Brand    : ").append(nvl(getBrand())).append("\n");
        sb.append("Price    : ").append(getFormattedPrice()).append("\n");

        if (getDiscountPercent() > 0)
            sb.append("Discount : ").append(String.format("%.1f%%", getDiscountPercent()))
                    .append(" OFF\n");

        sb.append("Deal     : ").append(getDealLabel()).append("\n");
        sb.append("Score    : ").append(String.format("%.0f / 100", computeDealScore()))
                .append("\n\n");

        sb.append("--- Specifications ---\n");
        sb.append("Display  : ").append(nvl(screenSize)).append("\n");
        sb.append("Processor: ").append(nvl(processor)).append("\n");
        sb.append("RAM      : ").append(nvl(ram)).append("\n");
        sb.append("Storage  : ").append(nvl(storage)).append("\n");
        sb.append("Battery  : ").append(batteryMah > 0 ? batteryMah + " mAh" : "N/A").append("\n");
        sb.append("Rear Cam : ").append(nvl(rearCamera)).append("\n");
        sb.append("Front Cam: ").append(nvl(frontCamera)).append("\n");
        sb.append("OS       : ").append(nvl(operatingSystem)).append("\n");
        sb.append("5G       : ").append(has5G ? "Yes" : "No").append("\n");

        sb.append("\nSource   : ").append(nvl(getSiteName())).append("\n");
        sb.append("In Stock : ").append(isInStock() ? "Yes" : "No");
        return sb.toString();
    }

    /**
     * Returns a one-line spec string for the table's type column tooltip.
     * Example: "6.7 inch | 5000 mAh | Snapdragon 8 Gen 3 | 5G"
     */
    public String getSpecSummary() {
        return String.format("%s | %s | %s | %s",
                nvl(screenSize),
                batteryMah > 0 ? batteryMah + " mAh" : "N/A",
                nvl(processor),
                has5G ? "5G" : "4G");
    }

    @Override
    public String toString() {
        return String.format(
                "PhoneProduct{title='%s', price=%s, site='%s', " +
                        "screen='%s', battery=%dmAh, deal='%s'}",
                getTitle(), getFormattedPrice(), getSiteName(),
                nvl(screenSize), batteryMah, getDealLabel()
        );
    }

    // =========================================================================
    //  GETTERS & SETTERS
    // =========================================================================

    public String  getScreenSize()              { return screenSize; }
    public void    setScreenSize(String v)      { this.screenSize = v; }

    public int     getBatteryMah()              { return batteryMah; }
    public void    setBatteryMah(int v)         { this.batteryMah = v; }

    public String  getProcessor()               { return processor; }
    public void    setProcessor(String v)       { this.processor = v; }

    public String  getRam()                     { return ram; }
    public void    setRam(String v)             { this.ram = v; }

    public String  getStorage()                 { return storage; }
    public void    setStorage(String v)         { this.storage = v; }

    public String  getRearCamera()              { return rearCamera; }
    public void    setRearCamera(String v)      { this.rearCamera = v; }

    public String  getFrontCamera()             { return frontCamera; }
    public void    setFrontCamera(String v)     { this.frontCamera = v; }

    public String  getOperatingSystem()         { return operatingSystem; }
    public void    setOperatingSystem(String v) { this.operatingSystem = v; }

    public boolean isHas5G()                    { return has5G; }
    public void    setHas5G(boolean v)          { this.has5G = v; }

    // ─── Private helper ───────────────────────────────────────────────────────

    /** Returns "N/A" if the string is null or empty — keeps summaries clean. */
    private String nvl(String s) {
        return (s != null && !s.isBlank()) ? s : "N/A";
    }
}