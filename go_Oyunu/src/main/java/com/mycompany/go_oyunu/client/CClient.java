/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package client;

import common.Message;
import common.MessageType;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 *
 * @author harnk
 */
public class CClient extends Thread {

    private ObjectInputStream in;
    private ObjectOutputStream out;
    private GoGame game;
    private String oyuncuAdi;
    private GameGUI gui;
    private boolean guiStarted = false;
    private String playerColor = "";
    private int colorInt;
    private boolean gameEnded = false;

    public CClient(ObjectInputStream in, GoGame game, String oyuncuAdi, ObjectOutputStream out) {
        this.in = in;
        this.out = out;
        this.game = game;
        this.oyuncuAdi = oyuncuAdi;
    }

    @Override
    public void run() {
        try {
            while (true) {
                Message msg = (Message) in.readObject();
                switch (msg.getType()) {
                    case GAME_END:
                        if (gameEnded) {
                            break;
                        }
                        gameEnded = true;
                        String content = msg.getContent();
                        SwingUtilities.invokeLater(() -> {
                            game.setMyTurn(false);
                            gui.updateTurnIndicator(false);
                            gui.setVisible(false);
                            JOptionPane.showMessageDialog(null, content, "Oyun Bitti", JOptionPane.INFORMATION_MESSAGE);
                        });
                        break;
                    case WAITING:
                        content = msg.getContent();
                        if (content.contains("Rakip bekleniyor")) {
                            int select = JOptionPane.showConfirmDialog(null, content + "\nBeklemek ister misiniz?", "Rakip Bekleniyor", JOptionPane.YES_NO_OPTION);
                            if (select == JOptionPane.NO_OPTION) {
                                JOptionPane.showMessageDialog(null, "Oyun iptal edildi. Çıkılıyor...");
                                System.exit(0);
                            }
                        } else if (content.contains("Rakip yeni oyunu reddetti")) {
                            int sec = JOptionPane.showConfirmDialog(null, content + "\nBeklemeye devam etmek ister misiniz?", "Rakip Oyunu Reddetti", JOptionPane.YES_NO_OPTION);
                            if (sec == JOptionPane.NO_OPTION) {
                                System.exit(0);
                            }
                        } else if (content.contains("Rakibin kararı bekleniyor")) {
                            JOptionPane.showMessageDialog(gui, content);
                        } else if (content.contains("Yeni oyuncu bekleniyor")) {
                            JOptionPane.showMessageDialog(gui, content);
                        } else if (content.contains("Yeni oyun başlatmak ister misiniz")) {
                            int response = JOptionPane.showConfirmDialog(null, content, "Yeni Oyun", JOptionPane.YES_NO_OPTION);
                            if (response == JOptionPane.YES_OPTION) {
                                try {
                                    game.resetGame();
                                    gui.updateBoard();
                                    out.writeObject(new Message(MessageType.RESTART, "Yeni oyun başlatılıyor", -1, -1, oyuncuAdi));
                                    out.flush();
                                } catch (Exception ex) {
                                    JOptionPane.showMessageDialog(gui, "Restart mesajı gönderilemedi: " + ex.getMessage());
                                }
                            } else {
                                try {
                                    out.writeObject(new Message(MessageType.GAME_END, "Oynamak istemiyorum", -1, -1, oyuncuAdi));
                                    out.flush();
                                } catch (Exception ex) {
                                    JOptionPane.showMessageDialog(gui, "Çıkış mesajı gönderilemedi: " + ex.getMessage());
                                }
                                JOptionPane.showMessageDialog(gui, "Oyun sonlandırıldı.");
                                System.exit(0);
                            }
                        }
                        break;
                    case GAME_END_WITH_RESTART:
                        if (gameEnded) {
                            break;
                        }
                        gameEnded = true;
                        String message = msg.getContent();
                        SwingUtilities.invokeLater(() -> {
                            gui.setVisible(false);
                            int response = JOptionPane.showConfirmDialog(null, message, "Oyun Bitti", JOptionPane.YES_NO_OPTION);
                            if (response == JOptionPane.YES_OPTION) {
                                try {
                                    out.writeObject(new Message(MessageType.RESTART, "Yeni oyun başlatılıyor", -1, -1, oyuncuAdi));
                                    out.flush();
                                    gameEnded = false;
                                } catch (Exception ex) {
                                    JOptionPane.showMessageDialog(null, "Restart mesajı gönderilemedi: " + ex.getMessage());
                                    System.exit(0);
                                }
                            } else {
                                try {
                                    out.writeObject(new Message(MessageType.GAME_END, "Oynamak istemiyorum", -1, -1, oyuncuAdi));
                                    out.flush();
                                    JOptionPane.showMessageDialog(null, "Oyun sonlandırıldı.");
                                    System.exit(0);
                                } catch (Exception ex) {
                                    JOptionPane.showMessageDialog(null, "Çıkış mesajı gönderilemedi: " + ex.getMessage());
                                    System.exit(0);
                                }
                            }
                        });
                        break;
                    /*case START:
                        String rakipAdi = msg.getContent();
                        playerColor = msg.getPlayerColor();
                        gameEnded = false; // Yeni oyun için sıfırla
                        boolean isMyTurn = msg.isYourTurn();
                        String black = playerColor.equals("BLACK") ? oyuncuAdi : rakipAdi;
                        String white = playerColor.equals("WHITE") ? oyuncuAdi : rakipAdi;
                        colorInt = playerColor.equals("BLACK") ? 1 : 2;

                        SwingUtilities.invokeLater(() -> {
                            if (gui == null || !guiStarted) {
                                gui = new GameGUI(black, white, game, oyuncuAdi, colorInt, out);
                                gui.setVisible(true);
                                guiStarted = true;
                            } else {
                                game.resetGame(); // Önce oyun mantığını sıfırla
                                gui.resetUI(black, white);
                                gui.updateBoard();
                                gui.setVisible(true);
                            }
                            // Sıra bilgisini GoGame veya GUI'ye ilet
                            game.setMyTurn(isMyTurn); // <-- GoGame sınıfında böyle bir fonksiyon yoksa eklemelisin!
                            gui.updateTurnIndicator(isMyTurn); // <-- GUI'de böyle bir fonksiyon yoksa eklemelisin!
                        });
                        break;*/
                    case START:
                        String rakipAdi = msg.getContent();
                        playerColor = msg.getPlayerColor();
                        gameEnded = false;
                        boolean isMyTurn = msg.isYourTurn();
                        String black = playerColor.equals("BLACK") ? oyuncuAdi : rakipAdi;
                        String white = playerColor.equals("WHITE") ? oyuncuAdi : rakipAdi;
                        colorInt = playerColor.equals("BLACK") ? 1 : 2;

                        SwingUtilities.invokeLater(() -> {
                            if (gui != null) {
                                gui.dispose();
                                gui = null;
                            }
                            game.resetGame();
                            gui = new GameGUI(black, white, game, oyuncuAdi, colorInt, out);
                            gui.setVisible(true);
                            guiStarted = true;
                            game.setMyTurn(isMyTurn);
                            gui.updateTurnIndicator(isMyTurn);
                        });
                        break;

                    case MOVE:
                        int x = msg.getX();
                        int y = msg.getY();
                        int incomingColor = msg.getPlayerColor().equals("BLACK") ? 1 : 2;
                        SwingUtilities.invokeLater(() -> {
                            game.applyMove(x, y, incomingColor);
                            game.setMyTurn(true); // Rakip oynadı, şimdi sıra sende!
                            gui.updateTurnIndicator(true);
                            gui.updateBoard();
                        });
                        break;
                    case RESTART:
                        SwingUtilities.invokeLater(() -> {
                            game.resetGame();
                            gui.updateBoard();
                        });
                        break;
                    case TIMEOUT:
                        JOptionPane.showMessageDialog(gui, msg.getContent());
                        System.exit(0);
                        break;
                    case PASS:
                        JOptionPane.showMessageDialog(gui, msg.getContent());
                        game.registerPass();
                        if (game.getConsecutivePasses() >= 2) {
                            colorInt = playerColor.equals("BLACK") ? 1 : 2;
                            int score = game.calculateScore(colorInt);
                            try {
                                out.writeObject(new Message(MessageType.SCORE_REPORT, String.valueOf(score), -1, -1, oyuncuAdi, playerColor));
                                out.flush();
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(gui, "Puan gönderilemedi: " + ex.getMessage());
                            }
                        } else {
                            game.switchTurn();
                            gui.updateBoard();
                            game.setMyTurn(true); // Rakip pas geçti, sıra sende!
                            gui.updateTurnIndicator(true);
                        }
                        break;
                    case ERROR:
                        SwingUtilities.invokeLater(() -> {
                            JOptionPane.showMessageDialog(gui, msg.getContent(), "Hata", JOptionPane.ERROR_MESSAGE);
                        });
                        break;
                    case SCORE_REQUEST:
                        colorInt = playerColor.equals("BLACK") ? 1 : 2;
                        int score = game.calculateScore(colorInt);
                        String detay = game.calculateScoreDetails(colorInt);
                        try {
                            out.writeObject(new Message(MessageType.SCORE_REPORT, String.valueOf(score), -1, -1, oyuncuAdi, playerColor));
                            out.flush();
                            JOptionPane.showMessageDialog(gui, detay, "Skor Detayı", JOptionPane.INFORMATION_MESSAGE);
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(gui, "Puan gönderilemedi: " + ex.getMessage());
                        }
                        break;
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(gui, "Bağlantı sunucu tarafından kesildi: " + e.getMessage());
        }
    }
}
