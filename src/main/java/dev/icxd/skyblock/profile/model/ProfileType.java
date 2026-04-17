package dev.icxd.skyblock.profile.model;

public enum ProfileType {
    NORMAL(true, true, true, false),
    IRONMAN(false, false, false, false),
    BINGO(false, false, false, true);

    private final boolean canTrade;
    private final boolean canUseAuctionHouse;
    private final boolean canUseBazaar;
    private final boolean temporary;

    ProfileType(boolean canTrade, boolean canUseAuctionHouse, boolean canUseBazaar, boolean temporary) {
        this.canTrade = canTrade;
        this.canUseAuctionHouse = canUseAuctionHouse;
        this.canUseBazaar = canUseBazaar;
        this.temporary = temporary;
    }

    public boolean canTrade() {
        return canTrade;
    }

    public boolean canUseAuctionHouse() {
        return canUseAuctionHouse;
    }

    public boolean canUseBazaar() {
        return canUseBazaar;
    }

    public boolean temporary() {
        return temporary;
    }
}
