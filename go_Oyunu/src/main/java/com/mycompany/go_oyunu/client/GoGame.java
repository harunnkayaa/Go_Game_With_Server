/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package client;

import java.util.HashSet;
import java.util.Set;

/**
 *
 * @author harnk
 */
public class GoGame {

    private int[][] board;
    private int[][] previousBoard; // KO kuralı için önceki tahta
    private static final int SIZE = 13;
    private int currentTurn = 1; // 1 = Black, 2 = White
    private String lastInvalidReason = "";
    private int consecutivePasses = 0;
    private int capturedByBlack = 0; // Siyahın yakaladığı taş sayısı
    private int capturedByWhite = 0; // Beyazın yakaladığı taş sayısı
    private boolean myTurn = false;

    public GoGame(String playerName) {
        board = new int[SIZE][SIZE];
        previousBoard = new int[SIZE][SIZE];
    }

    public void setMyTurn(boolean myTurn) {
        this.myTurn = myTurn;
    }

    public boolean isMyTurn() {
        return myTurn;
    }

    public void registerPass() {
        consecutivePasses++;
    }

    public void resetPasses() {
        consecutivePasses = 0;
    }

    public int getConsecutivePasses() {
        return consecutivePasses;
    }

    public boolean isPlayerTurn(int playerColor) {
        return currentTurn == playerColor;
    }

    public void switchTurn() {
        currentTurn = (currentTurn == 1) ? 2 : 1;
    }

    public String getLastInvalidReason() {
        return lastInvalidReason;
    }

    public String getWinnerColor() {
        int blackScore = calculateScore(1);
        int whiteScore = calculateScore(2);

        if (blackScore > whiteScore) {
            return "BLACK";
        } else if (whiteScore > blackScore) {
            return "WHITE";
        } else {
            return "DRAW"; // eşitlik durumu için özel durum
        }
    }

    public boolean isValidMove(int x, int y, int color) {
        lastInvalidReason = "";

        if (!isInBounds(x, y)) {
            lastInvalidReason = "Tahta dışında bir konum seçtiniz.";
            return false;
        }

        if (board[x][y] != 0) {
            lastInvalidReason = "Bu konuma zaten taş yerleştirilmiş.";
            return false;
        }

        if (!isPlayerTurn(color)) {
            lastInvalidReason = "Sıra sizde değil!";
            return false;
        }

        int[][] backup = copyBoard(board); // tahtayı yedekle
        board[x][y] = color;

        int enemyColor = (color == 1) ? 2 : 1;
        removeDeadStones(x, y, enemyColor, false);

        boolean hasLiberty = hasLiberty(x, y, color, new boolean[SIZE][SIZE]);
        boolean isKo = isBoardEqual(previousBoard, board); // KO kontrolü

        board = backup; // tahtayı eski haline getir

        if (!hasLiberty) {
            lastInvalidReason = "Hamleniz sonucunda taşın özgürlüğü kalmıyor (Suicide kuralı).";
            return false;
        }

        if (isKo) {
            lastInvalidReason = "Ko kuralı ihlali: Önceki tahta durumuna dönülmez.";
            return false;
        }

        return true;
    }


    /*public boolean isValidMove(int x, int y, int color) {
    if (!isInBounds(x, y) || board[x][y] != 0 || !isPlayerTurn(color)) return false;

    int[][] backup = copyBoard(board);
    board[x][y] = color;

    boolean hasLiberty = hasLiberty(x, y, color, new boolean[SIZE][SIZE]);

    // Düşman taşı alınıyor mu (ama tahtayı değiştirmeden test edilecek)
    boolean capturesEnemy = false;
    int enemyColor = (color == 1) ? 2 : 1;

    for (int[] dir : new int[][]{{1,0},{-1,0},{0,1},{0,-1}}) {
        int nx = x + dir[0];
        int ny = y + dir[1];
        if (isInBounds(nx, ny) && board[nx][ny] == enemyColor) {
            if (!hasLiberty(nx, ny, enemyColor, new boolean[SIZE][SIZE])) {
                capturesEnemy = true;
                break;
            }
        }
    }

    boolean isKo = isBoardEqual(previousBoard, board);
    board = backup;

    return (hasLiberty || capturesEnemy) && !isKo;
}
     */
    public void applyMove(int x, int y, int color) {
        previousBoard = copyBoard(board);
        board[x][y] = color;
        int enemyColor = (color == 1) ? 2 : 1;
        removeDeadStones(x, y, enemyColor, true); // PUAN YAZILSIN
        resetPasses();
        switchTurn();
    }

    private boolean hasLiberty(int x, int y, int color, boolean[][] visited) {
        if (!isInBounds(x, y) || visited[x][y]) {
            return false;
        }
        visited[x][y] = true;
        if (board[x][y] == 0) {
            return true;
        }
        if (board[x][y] != color) {
            return false;
        }
        return hasLiberty(x + 1, y, color, visited)
                || hasLiberty(x - 1, y, color, visited)
                || hasLiberty(x, y + 1, color, visited)
                || hasLiberty(x, y - 1, color, visited);
    }

    /*private void removeDeadStones(int x, int y, int targetColor) {
        Set<String> visited = new HashSet<>();
        for (int[] dir : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int nx = x + dir[0];
            int ny = y + dir[1];
            if (isInBounds(nx, ny) && board[nx][ny] == targetColor) {
                if (!hasLiberty(nx, ny, targetColor, new boolean[SIZE][SIZE])) {
                    removeGroup(nx, ny, targetColor, visited);
                }
            }
        }
    }*/

 /* private void removeGroup(int x, int y, int color, Set<String> visited) {
        if (!isInBounds(x, y) || board[x][y] != color || visited.contains(x + "-" + y)) {
            return;
        }

        board[x][y] = 0;
        visited.add(x + "-" + y);

        // 🟢 Yakalayan oyuncuya +1 puan yaz
        if (color == 1) {
            capturedByWhite++; // siyah taş silindi → beyaz yakaladı
        } else if (color == 2) {
            capturedByBlack++; // beyaz taş silindi → siyah yakaladı
        }

        for (int[] dir : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            removeGroup(x + dir[0], y + dir[1], color, visited);
        }
    }*/
    private void removeDeadStones(int x, int y, int targetColor, boolean countScore) {
        Set<String> visited = new HashSet<>();
        int[] countCaptured = new int[]{0};

        for (int[] dir : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int nx = x + dir[0];
            int ny = y + dir[1];
            if (isInBounds(nx, ny) && board[nx][ny] == targetColor) {
                if (!hasLiberty(nx, ny, targetColor, new boolean[SIZE][SIZE])) {
                    removeGroup(nx, ny, targetColor, visited, countCaptured);
                }
            }
        }

        if (countScore) {
            if (targetColor == 1) {
                capturedByWhite += countCaptured[0];
            } else if (targetColor == 2) {
                capturedByBlack += countCaptured[0];
            }
        }
    }

    private void removeGroup(int x, int y, int color, Set<String> visited, int[] countCaptured) {
        String key = x + "-" + y;
        if (!isInBounds(x, y) || board[x][y] != color || visited.contains(key)) {
            return;
        }

        visited.add(key);
        board[x][y] = 0;
        countCaptured[0]++; // 🟢 sadece burada sayılıyor, çift sayım engelleniyor

        for (int[] dir : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            removeGroup(x + dir[0], y + dir[1], color, visited, countCaptured);
        }
    }

    /* private void removeGroup(int x, int y, int color, Set<String> visited) {
    String key = x + "-" + y;

    if (!isInBounds(x, y) || board[x][y] != color || visited.contains(key)) {
        return;
    }

    visited.add(key); // 🟢 İlk olarak visited'a ekle

    board[x][y] = 0;

    // 🟢 Şimdi güvenle yakalama puanını artır
    if (color == 1) {
        capturedByWhite++;
    } else if (color == 2) {
        capturedByBlack++;
    }

    for (int[] dir : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
        removeGroup(x + dir[0], y + dir[1], color, visited);
    }
}*/
    private boolean isInBounds(int x, int y) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE;
    }

    private int[][] copyBoard(int[][] src) {
        int[][] copy = new int[SIZE][SIZE];
        for (int i = 0; i < SIZE; i++) {
            System.arraycopy(src[i], 0, copy[i], 0, SIZE);
        }
        return copy;
    }

    private boolean isBoardEqual(int[][] a, int[][] b) {
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                if (a[i][j] != b[i][j]) {
                    return false;
                }
            }
        }
        return true;
    }

    public int[][] getBoard() {
        return board;
    }

    public void resetGame() {
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                board[i][j] = 0;
                previousBoard[i][j] = 0;
            }
        }
        currentTurn = 1; // Siyah başlar
        capturedByBlack = 0;
        capturedByWhite = 0;

    }

    /*public int calculateScore(int playerColor) {
        int stones = 0;
        int territory = 0;

        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                if (board[i][j] == playerColor) {
                    stones++;
                } else if (board[i][j] == 0 && isTerritoryOf(i, j, playerColor)) {
                    territory++;
                }
            }
        }

        double komi = (playerColor == 2) ? 5.5 : 0; // beyaz için 5.5 komi

        return (int) (stones + territory + komi);

    }*/
    public int calculateScore(int playerColor) {
        int stones = 0;
        int territory = 0;
        int captured = (playerColor == 1) ? capturedByBlack : capturedByWhite;

        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                if (board[i][j] == playerColor) {
                    stones++;
                } else if (board[i][j] == 0 && isTerritoryOf(i, j, playerColor)) {
                    territory++;
                }
            }
        }

        double komi = (playerColor == 2) ? 5.5 : 0;

        return (int) Math.round(stones + territory + captured + komi);
    }

    private boolean isTerritoryOf(int x, int y, int playerColor) {
        boolean[][] visited = new boolean[SIZE][SIZE];
        Set<Integer> surroundingColors = new HashSet<>();
        return exploreTerritory(x, y, visited, surroundingColors)
                && surroundingColors.size() == 1
                && surroundingColors.contains(playerColor);
    }

    private boolean exploreTerritory(int x, int y, boolean[][] visited, Set<Integer> surroundingColors) {
        if (!isInBounds(x, y) || visited[x][y]) {
            return true;
        }
        visited[x][y] = true;

        if (board[x][y] == 1 || board[x][y] == 2) {
            surroundingColors.add(board[x][y]);
            return true;
        }

        boolean result = true;
        for (int[] dir : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            result &= exploreTerritory(x + dir[0], y + dir[1], visited, surroundingColors);
        }

        return result;
    }

    public String calculateScoreDetails(int playerColor) {
        int stones = 0;
        int territory = 0;
        int captured = (playerColor == 1) ? capturedByBlack : capturedByWhite;
        double komi = (playerColor == 2) ? 5.5 : 0;

        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                if (board[i][j] == playerColor) {
                    stones++;
                } else if (board[i][j] == 0 && isTerritoryOf(i, j, playerColor)) {
                    territory++;
                }
            }
        }
        double total = stones + territory + captured + komi;

        return "⏹️ Renk: " + (playerColor == 1 ? "Siyah" : "Beyaz")
                + "\nTaş Sayısı (Stone): " + stones
                + "\nÇevrelenen Alan (Territory): " + territory
                + "\nYakaladığı Taş (Captured): " + captured
                + "\nKomi: " + komi
                + "\n➕ Toplam Puan: " + String.format("%.1f", total);
    }
}
