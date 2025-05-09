/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package server;

import common.Message;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 *
 * @author harnk
 */
    // GameRoom iç sınıfı
  /*public static class GameRoom {

        private SClient player1;
        private SClient player2;
        private String roomId;
        private boolean gameStarted;
        private int[][] board;
        private static final int SIZE = 13;
        private int passCount;
        private Map<String, Integer> roomScores;

        public GameRoom(SClient p1, SClient p2) {
            this.player1 = p1;
            this.player2 = p2;
            this.roomId = UUID.randomUUID().toString();
            this.gameStarted = false;
            this.board = new int[SIZE][SIZE];
            this.passCount = 0;
            this.roomScores = new HashMap<>();
        }

        public boolean hasPlayer(SClient player) {
            return player1 == player || player2 == player;
        }

        public SClient getOpponent(SClient player) {
            return player1 == player ? player2 : player1;
        }

        public void broadcast(Message msg) {
            try {
                player1.sendMessage(msg);
                player2.sendMessage(msg);
            } catch (Exception e) {
                System.err.println("Broadcast hatası: " + e.getMessage());
            }
        }

        public void resetGame() {
            board = new int[SIZE][SIZE];
            passCount = 0;
            roomScores.clear();
            gameStarted = true;
        }
    }
*/