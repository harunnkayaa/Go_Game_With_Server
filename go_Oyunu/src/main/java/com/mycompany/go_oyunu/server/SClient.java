/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package server;

import common.Message;
import common.MessageType;
import static common.MessageType.GAME_END;
import static common.MessageType.MOVE;
import static common.MessageType.PASS;
import static common.MessageType.RESTART;
import static common.MessageType.SCORE_REPORT;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 *
 * @author harnk
 */
public class SClient extends Thread {
// Static değişkenler - tüm clientlar için ortak

    /*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
     */
// Static değişkenler - tüm clientlar için ortak
    private static final Object globalLock = new Object();
    private static Map<String, GameRoom> gameRooms = new HashMap<>();
    private static List<SClient> waitingPlayers = new ArrayList<>();
    // private static Map<String, Boolean> restartChoices = new HashMap<>();

    // Instance değişkenler - her client için ayrı
    private Socket socket;
    private ObjectInputStream in;
    private ObjectOutputStream out;
    public String playerName;
    public String playerColor;
    private GameRoom currentRoom;
    private boolean waitingForSecondPlayerInitially = false;

    // GameRoom iç sınıfı
    private static class GameRoom {

        private SClient player1;
        private SClient player2;
        private String roomId;
        private boolean gameStarted;
        private int[][] board;
        private static final int SIZE = 13;
        private int passCount;
        private int currentTurn = 1; // Siyah başlar (1=Siyah, 2=Beyaz)
        private int consecutivePasses = 0;  // Art arda pas sayısı
        private boolean lastMoveWasPass = false; // Son hamle pas mı?
        private final Map<String, Integer> roomScores;
        private final Map<String, Boolean> restartChoices;
        private final Map<String, Boolean> endChoices;
        private final Object lock = new Object(); // Room için özel lock

        public GameRoom(SClient p1, SClient p2) {
            this.player1 = p1;
            this.player2 = p2;
            this.roomId = UUID.randomUUID().toString();
            this.gameStarted = false;
            this.board = new int[SIZE][SIZE];
            this.passCount = 0;
            this.roomScores = new HashMap<>();
            this.restartChoices = new HashMap<>();
            this.endChoices = new HashMap<>();
        }

        public void startGame() {
            synchronized (lock) {
                this.gameStarted = true;
                this.currentTurn = 1;
                this.consecutivePasses = 0;
                this.lastMoveWasPass = false;
                this.roomScores.clear();
                this.restartChoices.clear();
                this.endChoices.clear();
            }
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
            synchronized (lock) {
                board = new int[SIZE][SIZE];
                consecutivePasses = 0;
                lastMoveWasPass = false;
                currentTurn = 1;
                gameStarted = false; // Önce false
                roomScores.clear();
                restartChoices.clear();
                endChoices.clear();
                gameStarted = true;  // Sonra true
            }
        }

        public void cleanupRoom() {
            synchronized (lock) {
                if (player1 != null) {
                    player1.currentRoom = null;
                }
                if (player2 != null) {
                    player2.currentRoom = null;
                }
                player1 = null;
                player2 = null;
                gameStarted = false;
            }
        }

        public void handlePass() {
            if (lastMoveWasPass) {
                consecutivePasses++;
            } else {
                consecutivePasses = 1;
            }
            lastMoveWasPass = true;
        }

        public void handleMove() {
            consecutivePasses = 0;
            lastMoveWasPass = false;
        }

        public boolean isGameEndByPass() {
            return consecutivePasses >= 2;
        }
    }

    public SClient(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try {
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());

            Message incoming = (Message) in.readObject();
            if (incoming.getType() == MessageType.PLAYER_NAME) {
                playerName = incoming.getContent();
                System.out.println("Oyuncu bağlandı: " + playerName);
            }

            synchronized (waitingPlayers) {
                if (waitingPlayers.isEmpty()) {
                    // İlk bekleyen oyuncu
                    waitingPlayers.add(this);
                    sendMessage(new Message(MessageType.WAITING, "Rakip bekleniyor...", -1, -1, "server"));
                    waitingForSecondPlayerInitially = true;

                    // Timeout kontrolü
                    new Thread(() -> {
                        try {
                            Thread.sleep(20000);
                            synchronized (waitingPlayers) {
                                if (waitingPlayers.contains(this) && currentRoom == null && waitingForSecondPlayerInitially) {
                                    waitingPlayers.remove(this);
                                    sendMessage(new Message(MessageType.TIMEOUT, "Oyun başlatılamadı. Diğer oyuncu gelmedi.", -1, -1, "server"));
                                    socket.close();
                                }
                            }
                        } catch (Exception e) {
                            System.err.println("Timeout hatası: " + e.getMessage());
                        }
                    }).start();

                } else {
                    // Eşleşme yapılabilir
                    SClient opponent = waitingPlayers.get(0);
                    waitingPlayers.remove(0);

                    // Yeni oda oluştur
                    GameRoom room = new GameRoom(opponent, this);
                    gameRooms.put(room.roomId, room);

                    currentRoom = room;
                    opponent.currentRoom = room;
                    opponent.waitingForSecondPlayerInitially = false;

                    // Oyunu başlat
                    opponent.sendMessage(new Message(MessageType.START, playerName, -1, -1, "server", "BLACK", true));
                    sendMessage(new Message(MessageType.START, opponent.playerName, -1, -1, "server", "WHITE", false));

                    opponent.playerColor = "BLACK";
                    playerColor = "WHITE";

                    room.gameStarted = true;
                    System.out.println("Yeni oda oluşturuldu: " + room.roomId);
                }
            }

            // Ana mesaj dinleme döngüsü
            while (true) {
                Message msg = (Message) in.readObject();

                if (currentRoom != null) {
                    switch (msg.getType()) {
                        case MOVE:
                            currentRoom.handleMove(); // Hamle yapıldığında pas sayacını sıfırla
                            currentRoom.getOpponent(this).sendMessage(msg);
                            break;

                        case PASS:
                            currentRoom.handlePass(); // Pas yapıldığında sayacı güncelle
                            currentRoom.getOpponent(this).sendMessage(new Message(
                                    MessageType.PASS,
                                    "Rakip pas geçti", -1, -1, "server"
                            ));

                            if (currentRoom.isGameEndByPass()) {
                                currentRoom.broadcast(new Message(
                                        MessageType.SCORE_REQUEST,
                                        "Lütfen skorunuzu hesaplayıp gönderin.", -1, -1, "server"
                                ));
                            }
                            break;

                        /*case SCORE_REPORT:
                            int score = Integer.parseInt(msg.getContent());
                            currentRoom.roomScores.put(playerColor, score);

                            if (currentRoom.roomScores.size() == 2) {
                                int blackScore = currentRoom.roomScores.get("BLACK");
                                int whiteScore = currentRoom.roomScores.get("WHITE");

                                String winner = blackScore > whiteScore ? "BLACK"
                                        : whiteScore > blackScore ? "WHITE" : null;

                                // Her oyuncuya özel mesaj gönder
                                for (SClient client : new SClient[]{currentRoom.player1, currentRoom.player2}) {
                                    String resultMessage;
                                    if (winner == null) {
                                        resultMessage = String.format("⚖️ Oyun berabere bitti!\nSkorlar:\nSiyah: %d\nBeyaz: %d\n\nYeni oyun başlatmak ister misiniz?", blackScore, whiteScore);
                                    } else if (client.playerColor.equals(winner)) {
                                        resultMessage = String.format("🎉 Tebrikler, kazandınız!\nSkorlar:\nSiyah: %d\nBeyaz: %d\n\nYeni oyun başlatmak ister misiniz?", blackScore, whiteScore);
                                    } else {
                                        resultMessage = String.format("🟥 Ne yazık ki kaybettiniz.\nSkorlar:\nSiyah: %d\nBeyaz: %d\n\nYeni oyun başlatmak ister misiniz?", blackScore, whiteScore);
                                    }
                                    client.sendMessage(new Message(
                                            MessageType.GAME_END_WITH_RESTART, // Yeni mesaj tipi
                                            resultMessage,
                                            -1, -1, "server"
                                    ));
                                }
                                currentRoom.roomScores.clear();
                                currentRoom.consecutivePasses = 0;
                                currentRoom.lastMoveWasPass = false;
                            }
                            break;*/
                        case SCORE_REPORT:
                            int score = Integer.parseInt(msg.getContent());
                            currentRoom.roomScores.put(playerColor, score);

                            if (currentRoom.roomScores.size() == 2) {
                                int blackScore = currentRoom.roomScores.get("BLACK");
                                int whiteScore = currentRoom.roomScores.get("WHITE");
                                String winner = blackScore > whiteScore ? "BLACK" : whiteScore > blackScore ? "WHITE" : null;

                                // Her oyuncuya özel mesaj gönder
                                for (SClient client : new SClient[]{currentRoom.player1, currentRoom.player2}) {
                                    String resultMessage;
                                    if (winner == null) {
                                        resultMessage = String.format("⚖️ Oyun berabere bitti!\nSkorlar:\nSiyah: %d\nBeyaz: %d\n\nYeni oyun başlatmak ister misiniz?", blackScore, whiteScore);
                                    } else if (client.playerColor.equals(winner)) {
                                        resultMessage = String.format("🎉 Tebrikler, kazandınız!\nSkorlar:\nSiyah: %d\nBeyaz: %d\n\nYeni oyun başlatmak ister misiniz?", blackScore, whiteScore);
                                    } else {
                                        resultMessage = String.format("🟥 Ne yazık ki kaybettiniz.\nSkorlar:\nSiyah: %d\nBeyaz: %d\n\nYeni oyun başlatmak ister misiniz?", blackScore, whiteScore);
                                    }
                                    client.sendMessage(new Message(MessageType.GAME_END_WITH_RESTART, resultMessage, -1, -1, "server"));
                                }
                                currentRoom.roomScores.clear();
                                currentRoom.consecutivePasses = 0;
                                currentRoom.lastMoveWasPass = false;
                                currentRoom.gameStarted = false; // Oyunu geçici olarak durdur
                            }
                            break;

                        case RESTART:
    synchronized (currentRoom.lock) {
                                currentRoom.restartChoices.put(playerName, true);
                                if (currentRoom.restartChoices.size() == 2) {
                                    if (currentRoom.restartChoices.values().stream().allMatch(v -> v)) {
                                        // Her iki oyuncu da yeni oyun istedi
                                        currentRoom.resetGame();
                                        currentRoom.gameStarted = false; // Önce false yapılmalı

                                        // Yeni oyun için oyuncuları sıfırla
                                        currentRoom.player1.playerColor = "BLACK";
                                        currentRoom.player2.playerColor = "WHITE";

                                        // Yeni oyunu başlat
                                        currentRoom.gameStarted = true;
                                        currentRoom.player1.sendMessage(new Message(MessageType.START,
                                                currentRoom.player2.playerName, -1, -1, "server", "BLACK", true));  // Siyah başlar
                                        currentRoom.player2.sendMessage(new Message(MessageType.START,
                                                currentRoom.player1.playerName, -1, -1, "server", "WHITE", false));
                                    } else {
                                        // Bir oyuncu istemedi
                                        for (SClient client : new SClient[]{currentRoom.player1, currentRoom.player2}) {
                                            if (client != null && client.isAliveAndConnected()) {
                                                if (currentRoom.restartChoices.get(client.playerName)) {
                                                    // Bu oyuncu devam etmek istiyor
                                                    client.currentRoom = null;
                                                    synchronized (waitingPlayers) {
                                                        waitingPlayers.add(client);
                                                        client.sendMessage(new Message(MessageType.WAITING,
                                                                "Yeni oyuncu bekleniyor...", -1, -1, "server"));
                                                    }
                                                } else {
                                                    // Bu oyuncu çıkmak istiyor
                                                    client.sendMessage(new Message(MessageType.GAME_END,
                                                            "Oyun sonlandırıldı.", -1, -1, "server"));
                                                    client.closeConnection();
                                                }
                                            }
                                        }
                                        gameRooms.remove(currentRoom.roomId);
                                    }
                                    currentRoom.restartChoices.clear();
                                } else {
                                    sendMessage(new Message(MessageType.WAITING,
                                            "Rakibin kararı bekleniyor...", -1, -1, "server"));
                                }
                            }
                            break;

                        /*case GAME_END:
                            if (msg.getContent().equals("Oynamak istemiyorum")) {
                                synchronized (currentRoom.lock) {
                                    // Bu oyuncu çıkmak istiyor
                                    sendMessage(new Message(MessageType.GAME_END,
                                            "Oyun sonlandırıldı.", -1, -1, "server"));

                                    // Rakibi waiting room'a al
                                    SClient opponent = currentRoom.getOpponent(this);
                                    if (opponent != null && opponent.isAliveAndConnected()) {
                                        opponent.currentRoom = null;
                                        synchronized (waitingPlayers) {
                                            waitingPlayers.add(opponent);
                                            opponent.sendMessage(new Message(MessageType.WAITING,
                                                    "Rakip ayrıldı. Yeni oyuncu bekleniyor...", -1, -1, "server"));
                                        }
                                    }

                                    // Odayı kapat
                                    gameRooms.remove(currentRoom.roomId);
                                    currentRoom = null;
                                    closeConnection();
                                }
                            }
                            break;*/
                        case GAME_END:
    synchronized (currentRoom.lock) {
                                // Oyunu terk eden oyuncu
                                sendMessage(new Message(MessageType.GAME_END, "Oyun sonlandırıldı.", -1, -1, "server"));

                                // Rakip oyuncu
                                SClient opponent = currentRoom.getOpponent(this);
                                if (opponent != null && opponent.isAliveAndConnected()) {
                                    // Rakibin mevcut oda bağlantısını temizle
                                    opponent.currentRoom = null;

                                    // Rakibi yeni bir oyuncu olarak waiting room'a ekle
                                    synchronized (waitingPlayers) {
                                        if (!waitingPlayers.contains(opponent)) {
                                            waitingPlayers.add(opponent);
                                            opponent.waitingForSecondPlayerInitially = true; // Önemli: yeni oyuncu gibi davranmasını sağla
                                            opponent.sendMessage(new Message(MessageType.WAITING,
                                                    "Rakip ayrıldı. Yeni oyuncu bekleniyor...", -1, -1, "server"));
                                        }
                                    }
                                }

                                // Odayı temizle
                                gameRooms.remove(currentRoom.roomId);
                                currentRoom = null;
                                closeConnection();
                            }
                            break;
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("Client bağlantısı kesildi: " + playerName);
            handleDisconnect();
        }
    }

    private void closeConnection() {
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("Socket kapatma hatası: " + e.getMessage());
        }
    }

    /*private void handleNewConnection() {
        synchronized (globalLock) {
            if (waitingPlayers.isEmpty()) {
                waitingPlayers.add(this);
                sendMessage(new Message(MessageType.WAITING,
                        "Rakip bekleniyor...", -1, -1, "server"));
            } else {
                SClient opponent = waitingPlayers.remove(0);
                createNewGame(opponent, this);
            }
        }
    }*/
    private void handleNewConnection() {
        synchronized (globalLock) {
            if (waitingPlayers.isEmpty()) {
                waitingPlayers.add(this);
                waitingForSecondPlayerInitially = true;
                sendMessage(new Message(MessageType.WAITING, "Rakip bekleniyor...", -1, -1, "server"));
            } else {
                SClient opponent = waitingPlayers.remove(0);
                opponent.waitingForSecondPlayerInitially = false;
                this.waitingForSecondPlayerInitially = false;

                // Yeni oyun oluştur
                GameRoom room = new GameRoom(opponent, this);
                gameRooms.put(room.roomId, room);

                // Oyuncuları odaya bağla
                opponent.currentRoom = room;
                this.currentRoom = room;

                // Renkleri ata
                opponent.playerColor = "BLACK";
                this.playerColor = "WHITE";

                // Oyunu başlat
                room.startGame();

                // Oyunculara bilgi gönder
                opponent.sendMessage(new Message(MessageType.START, this.playerName, -1, -1, "server", "BLACK",true));
                this.sendMessage(new Message(MessageType.START, opponent.playerName, -1, -1, "server", "WHITE", false));
            }
        }
    }

    private void createNewGame(SClient player1, SClient player2) {
        GameRoom room = new GameRoom(player1, player2);
        gameRooms.put(room.roomId, room);

        player1.currentRoom = room;
        player2.currentRoom = room;

        player1.playerColor = "BLACK";
        player2.playerColor = "WHITE";

        currentRoom.startGame();

        player1.sendMessage(new Message(MessageType.START,
                player2.playerName, -1, -1, "server", "BLACK", true));
        player2.sendMessage(new Message(MessageType.START,
                player1.playerName, -1, -1, "server", "WHITE", false));
    }

    private void handleGameEnd() {
        if (currentRoom != null) {
            SClient opponent = currentRoom.getOpponent(this);
            if (opponent != null && opponent.isAliveAndConnected()) {
                opponent.sendMessage(new Message(
                        MessageType.WAITING,
                        "Rakip oyunu terk etti. Yeni rakip bekleniyor.",
                        -1, -1, "server"
                ));
                synchronized (waitingPlayers) {
                    if (!waitingPlayers.contains(opponent) && opponent.isAliveAndConnected()) {
                        waitingPlayers.add(opponent);
                    }
                }
            }
            gameRooms.remove(currentRoom.roomId);
            currentRoom = null;
        }
    }

    private void handleDisconnect() {
        if (currentRoom != null) {
            SClient opponent = currentRoom.getOpponent(this);
            if (opponent != null && opponent.isAliveAndConnected()) {
                // 1. Rakibe sonucu bildir
                opponent.sendMessage(new Message(
                        MessageType.GAME_END,
                        "Rakibiniz oyunu terk etti, tebrikler kazandınız!",
                        -1, -1, "disconnect"
                ));
                // 2. Hemen ardından yeni oyun teklifi gönder
                opponent.sendMessage(new Message(
                        MessageType.WAITING,
                        "Yeni oyun başlatmak ister misiniz?",
                        -1, -1, "server"
                ));
                // 3. Rakibi bekleme listesine ekle
                synchronized (waitingPlayers) {
                    if (!waitingPlayers.contains(opponent) && opponent.isAliveAndConnected()) {
                        waitingPlayers.add(opponent);
                    }
                }
            }
            // 4. Odayı sil
            gameRooms.remove(currentRoom.roomId);
            currentRoom = null;
        }
        // 5. Kendini bekleme listesinden çıkar
        synchronized (waitingPlayers) {
            waitingPlayers.remove(this);
        }
        // 6. Soketi kapat
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("Socket kapatma hatası: " + e.getMessage());
        }
    }

    public void sendMessage(Message msg) {
        try {
            out.writeObject(msg);
            out.flush();
        } catch (IOException e) {
            System.err.println("Mesaj gönderilemedi: " + e.getMessage());
        }
    }

    public boolean isAliveAndConnected() {
        return socket != null && !socket.isClosed() && socket.isConnected();
    }

}