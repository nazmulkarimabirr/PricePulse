package com.pricepulse.models;

/**
 * LaptopProduct - Subclass of Product for laptop/computer products.
 *
 * OOP concepts demonstrated:
 *   - Inheritance    : extends Product, gets all 12 base fields for free
 *   - Encapsulation  : laptop-specific fields are private with getters/setters
 *   - Polymorphism   : overrides getProductType() and toString()
 *
 * Laptop-specific fields added on top of Product's base fields:
 *   processor, ram, storage, displaySize, operatingSystem,
 *   gpu, batteryLife, weightKg
 *
 * @author Nazmul Karim Abir - North South University (CSE 215)
 * @version 2.0.0
 */
public class LaptopProduct extends Product {

    // ─── Laptop-Specific Fields ───────────────────────────────────────────────
    private String processor;       // e.g. "Intel Core i7-12th Gen"
    private String ram;             // e.g. "16GB DDR5"
    private String storage;         // e.g. "512GB NVMe SSD"
    private String displaySize;     // e.g. "15.6 inch FHD IPS"
    private String operatingSystem; // e.g. "Windows 11 Home"
    private String gpu;             // e.g. "NVIDIA GeForce RTX 3060"
    private double batteryLifeHrs;  // e.g. 8.5 (hours)
    private double weightKg;        // e.g. 1.8 (kilograms)

    // ─── Constructors ─────────────────────────────────────────────────────────

    /** Required by Gson for JSON deserialization from cache files. */
    public LaptopProduct() {
        super();
        setCategory("Laptop");
    }

    /**
     * Minimal constructor — only base Product fields.
     * Laptop-specific fields can be set later via setters.
     * Used when API response has limited data.
     */
    public LaptopProduct(String title, double price, String currency, String productUrl,
                         double rating, double originalPrice, double discountedPrice,
                         double discountPercentage, String category, String brand,
                         String availability, String siteName) {
        super(title, price, currency, productUrl, rating, originalPrice,
                discountedPrice, discountPercentage, category, brand,
                availability, siteName);
    }

    /**
     * Full constructor — base fields + all laptop-specific fields.
     * Use this when complete laptop specs are available from the API.
     */
    public LaptopProduct(String title, double price, String currency, String productUrl,
                         double rating, double originalPrice, double discountedPrice,
                         double discountPercentage, String category, String brand,
                         String availability, String siteName,
                         String processor, String ram, String storage,
                         String displaySize, String operatingSystem, String gpu,
                         double batteryLifeHrs, double weightKg) {
        super(title, price, currency, productUrl, rating, originalPrice,
                discountedPrice, discountPercentage, category, brand,
                availability, siteName);
        this.processor      = processor;
        this.ram            = ram;
        this.storage        = storage;
        this.displaySize    = displaySize;
        this.operatingSystem= operatingSystem;
        this.gpu            = gpu;
        this.batteryLifeHrs = batteryLifeHrs;
        this.weightKg       = weightKg;
    }

    // =========================================================================
    //  OVERRIDDEN METHODS  (Polymorphism)
    // =========================================================================

    /**
     * Overrides Product.getProductType().
     * DashboardScreen's type column calls this — shows "Laptop" instead of
     * whatever string happens to be in the category field.
     */
    @Override
    public String getProductType() {
        return "Laptop";
    }

    /**
     * Returns a formatted multi-line summary of this laptop's specs.
     * Used by ProductDetailsPanel to display full product information.
     */
    public String getFormattedSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("LAPTOP: ").append(getTitle()).append("\n");
        sb.append("Brand    : ").append(nvl(getBrand())).append("\n");
        sb.append("Price    : ").append(getFormattedPrice()).append("\n");

        if (getDiscountPercent() > 0)
            sb.append("Discount : ").append(String.format("%.1f%%", getDiscountPercent()))
                    .append(" OFF\n");

        sb.append("Deal     : ").append(getDealLabel()).append("\n");
        sb.append("Score    : ").append(String.format("%.0f / 100", computeDealScore()))
                .append("\n\n");

        sb.append("--- Specifications ---\n");
        sb.append("Processor: ").append(nvl(processor)).append("\n");
        sb.append("RAM      : ").append(nvl(ram)).append("\n");
        sb.append("Storage  : ").append(nvl(storage)).append("\n");
        sb.append("Display  : ").append(nvl(displaySize)).append("\n");
        sb.append("GPU      : ").append(nvl(gpu)).append("\n");
        sb.append("OS       : ").append(nvl(operatingSystem)).append("\n");

        if (batteryLifeHrs > 0)
            sb.append("Battery  : ").append(batteryLifeHrs).append(" hrs\n");
        if (weightKg > 0)
            sb.append("Weight   : ").append(weightKg).append(" kg\n");

        sb.append("\nSource   : ").append(nvl(getSiteName())).append("\n");
        sb.append("In Stock : ").append(isInStock() ? "Yes" : "No");
        return sb.toString();
    }

    /**
     * Returns a one-line spec string for the table's type column tooltip.
     * Example: "i7-12th | 16GB DDR5 | 512GB SSD | 15.6 inch"
     */
    public String getSpecSummary() {
        return String.format("%s | %s | %s | %s",
                nvl(processor), nvl(ram), nvl(storage), nvl(displaySize));
    }

    @Override
    public String toString() {
        return String.format(
                "LaptopProduct{title='%s', price=%s, site='%s', " +
                        "cpu='%s', ram='%s', storage='%s', deal='%s'}",
                getTitle(), getFormattedPrice(), getSiteName(),
                nvl(processor), nvl(ram), nvl(storage), getDealLabel()
        );
    }

    // =========================================================================
    //  GETTERS & SETTERS
    // =========================================================================

    public String getProcessor()            { return processor; }
    public void   setProcessor(String v)    { this.processor = v; }

    public String getRam()                  { return ram; }
    public void   setRam(String v)          { this.ram = v; }

    public String getStorage()              { return storage; }
    public void   setStorage(String v)      { this.storage = v; }

    public String getDisplaySize()          { return displaySize; }
    public void   setDisplaySize(String v)  { this.displaySize = v; }

    public String getOperatingSystem()          { return operatingSystem; }
    public void   setOperatingSystem(String v)  { this.operatingSystem = v; }

    public String getGpu()                  { return gpu; }
    public void   setGpu(String v)          { this.gpu = v; }

    public double getBatteryLifeHrs()           { return batteryLifeHrs; }
    public void   setBatteryLifeHrs(double v)   { this.batteryLifeHrs = v; }

    public double getWeightKg()             { return weightKg; }
    public void   setWeightKg(double v)     { this.weightKg = v; }

    // ─── Backward compatibility — old code used int ramGB ─────────────────────

    /**
     * Kept for backward compatibility with your original constructor call.
     * New code should use getRam() which returns the full string e.g. "16GB DDR5".
     */
    public int getRamGB() {
        if (ram == null) return 0;
        try {
            // Extract just the number from "16GB DDR5" → 16
            return Integer.parseInt(ram.replaceAll("[^0-9]", "")
                    .replaceAll("^$", "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** @deprecated Use setRam(String) instead e.g. setRam("16GB DDR5") */
    @Deprecated
    public void setRamGB(int ramGB) {
        this.ram = ramGB + "GB";
    }

    // ─── Private helper ───────────────────────────────────────────────────────

    /** Returns "N/A" if the string is null or empty — keeps summaries clean. */
    private String nvl(String s) {
        return (s != null && !s.isBlank()) ? s : "N/A";
    }
}