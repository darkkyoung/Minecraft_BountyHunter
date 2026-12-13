package com.darkkyoung.bountyhunter.client;

/** Shared hue for a tier, with ink/bright variants for opposite background values. */
record TierPalette(int rim, int ink, int light) {
    static TierPalette of(String tier) {
        return switch (tier) {
            case "A" -> new TierPalette(0xFFEFB238, 0xFF674006, 0xFFFFD36C);
            case "B" -> new TierPalette(0xFF9E69E2, 0xFF532378, 0xFFDFC0FF);
            case "C" -> new TierPalette(0xFF449EDF, 0xFF104F85, 0xFF9ED8FF);
            case "D" -> new TierPalette(0xFF38A579, 0xFF145740, 0xFF99EDBB);
            case "E" -> new TierPalette(0xFF849EB2, 0xFF334D68, 0xFFB7D1E0);
            case "F" -> new TierPalette(0xFFAC886B, 0xFF5A3D28, 0xFFE2C3A9);
            default -> new TierPalette(0xFF77767D, 0xFF47434C, 0xFFCDC8D1);
        };
    }
}
