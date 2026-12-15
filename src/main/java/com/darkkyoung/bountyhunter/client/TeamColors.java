package com.darkkyoung.bountyhunter.client;

final class TeamColors {
    private TeamColors() {}
    static int fill(int team) {
        return switch(team) {
            case 0 -> 0xFF85534B;
            case 1 -> 0xFF415D82;
            case 2 -> 0xFF4C7350;
            case 3 -> 0xFF8A713F;
            default -> 0xFF38281F;
        };
    }
    static int accent(int team) {
        return switch(team) {
            case 0 -> 0xFFFFAAA0;
            case 1 -> 0xFFACD0FF;
            case 2 -> 0xFFB8EAB4;
            case 3 -> 0xFFFFDE83;
            default -> 0xFFD5B999;
        };
    }
}
