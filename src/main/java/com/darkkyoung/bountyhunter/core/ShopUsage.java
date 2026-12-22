package com.darkkyoung.bountyhunter.core;

/** Server-owned purchase history for one participant in one match. */
public record ShopUsage(int track, int refresh, int eye, int hunt) {
    public ShopUsage(int track,int refresh,int eye) { this(track,refresh,eye,0); }
    public static final ShopUsage NONE = new ShopUsage(0, 0, 0);
    public static final int INCREMENT = 100;
    public enum Product {
        TRACK(200), REFRESH(50), EYE(100), LUCKY(10), HUNT(300);
        public final int basePrice;
        Product(int basePrice) { this.basePrice = basePrice; }
    }
    public ShopUsage {
        if (track < 0 || refresh < 0 || eye < 0 || hunt < 0) throw new IllegalArgumentException("Invalid shop history");
    }
    public long price(Product product) {
        return product.basePrice + (long) INCREMENT * switch (product) {
            case TRACK -> track;
            case REFRESH -> refresh;
            case EYE -> eye;
            case HUNT -> hunt;
            case LUCKY -> 0;
        };
    }
    public ShopUsage purchased(Product product) {
        return switch (product) {
            case TRACK -> new ShopUsage(Math.incrementExact(track), refresh, eye, hunt);
            case REFRESH -> new ShopUsage(track, Math.incrementExact(refresh), eye, hunt);
            case EYE -> new ShopUsage(track, refresh, Math.incrementExact(eye), hunt);
            case HUNT -> new ShopUsage(track,refresh,eye,Math.incrementExact(hunt));
            case LUCKY -> this;
        };
    }
}
