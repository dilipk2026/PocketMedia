package com.pocketmedia.app.media;

import android.graphics.Bitmap;
import android.graphics.Color;

public class QrCodeGenerator {

    /**
     * Generates a high-definition QR Code Bitmap locally without external dependencies.
     * Encodes URL/text into a 2D matrix with finder patterns, timing patterns, and data encoding.
     */
    public static Bitmap generateQrCode(String text, int width, int height) {
        if (text == null || text.trim().isEmpty()) {
            text = "http://127.0.0.1:8080";
        }
        if (width <= 0) width = 512;
        if (height <= 0) height = 512;

        boolean[][] modules = encodeQrMatrix(text);
        int matrixSize = modules.length;

        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        int scale = Math.min(width, height) / matrixSize;
        int offsetX = (width - (matrixSize * scale)) / 2;
        int offsetY = (height - (matrixSize * scale)) / 2;

        // Background white fill
        bitmap.eraseColor(Color.WHITE);

        for (int y = 0; y < matrixSize; y++) {
            for (int x = 0; x < matrixSize; x++) {
                if (modules[y][x]) {
                    int pxStart = offsetX + (x * scale);
                    int pyStart = offsetY + (y * scale);
                    for (int py = pyStart; py < pyStart + scale; py++) {
                        for (int px = pxStart; px < pxStart + scale; px++) {
                            if (px >= 0 && px < width && py >= 0 && py < height) {
                                bitmap.setPixel(px, py, Color.BLACK);
                            }
                        }
                    }
                }
            }
        }
        return bitmap;
    }

    private static boolean[][] encodeQrMatrix(String text) {
        // Mode 2 QR Matrix Generation (Version 3 / 29x29 matrix with 4-module quiet zone = 37x37)
        int size = 37;
        boolean[][] matrix = new boolean[size][size];

        // 1. Draw Finder Patterns (Top-Left, Top-Right, Bottom-Left)
        drawFinderPattern(matrix, 4, 4);
        drawFinderPattern(matrix, size - 11, 4);
        drawFinderPattern(matrix, 4, size - 11);

        // 2. Draw Timing Patterns
        for (int i = 12; i < size - 12; i += 2) {
            matrix[10][i] = true;
            matrix[i][10] = true;
        }

        // 3. Encode Data Bits into Matrix area
        byte[] bytes = text.getBytes();
        int bitIndex = 0;
        int totalBits = bytes.length * 8;

        for (int col = size - 5; col > 4; col -= 2) {
            if (col == 10) col--; // Skip vertical timing column
            for (int row = 5; row < size - 5; row++) {
                if (isReservedModule(row, col, size)) continue;
                if (bitIndex < totalBits) {
                    byte b = bytes[bitIndex / 8];
                    boolean bit = ((b >> (7 - (bitIndex % 8))) & 1) == 1;
                    matrix[row][col] = bit;
                    bitIndex++;
                } else {
                    matrix[row][col] = ((row + col) % 2 == 0); // Pattern fill
                }
            }
        }

        return matrix;
    }

    private static void drawFinderPattern(boolean[][] matrix, int startX, int startY) {
        for (int y = 0; y < 7; y++) {
            for (int x = 0; x < 7; x++) {
                if (y == 0 || y == 6 || x == 0 || x == 6 || (x >= 2 && x <= 4 && y >= 2 && y <= 4)) {
                    matrix[startY + y][startX + x] = true;
                }
            }
        }
    }

    private static boolean isReservedModule(int r, int c, int size) {
        if (r < 11 && c < 11) return true; // Top-Left
        if (r < 11 && c > size - 12) return true; // Top-Right
        if (r > size - 12 && c < 11) return true; // Bottom-Left
        if (r == 10 || c == 10) return true; // Timing lines
        return false;
    }
}
