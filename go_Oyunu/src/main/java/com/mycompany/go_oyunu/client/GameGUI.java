/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package client;

import common.Message;
import common.MessageType;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.ObjectOutputStream;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 *
 * @author harnk
 */
public class GameGUI extends javax.swing.JFrame {

    private static final int SIZE = 13;
    private static final int CELL_SIZE = 40;
    private static final int OFFSET = 40;
    private GoGame game;
    private String currentPlayerName;
    private ObjectOutputStream out;
    private int playerColor; // 1 = BLACK, 2 = WHITE
    private JLabel blackLabel, whiteLabel;
    private JButton btn_pass;
    private JLabel turnLabel;
    private JButton btn_newgame;

    public GameGUI(String blackPlayer, String whitePlayer, GoGame game, String currentPlayerName, int playerColor, ObjectOutputStream out) {
        this.game = game;
        this.currentPlayerName = currentPlayerName;
        this.playerColor = playerColor;
        this.out = out;

        setTitle("Go Oyunu - 13x13");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(SIZE * CELL_SIZE + 2 * OFFSET, SIZE * CELL_SIZE + 2 * OFFSET + 90);
        setLayout(new BorderLayout());

        JPanel topPanel = new JPanel(new GridLayout(1, 3)); // 3 sütun!
blackLabel = new JLabel("Siyah: " + blackPlayer, SwingConstants.CENTER);
whiteLabel = new JLabel("Beyaz: " + whitePlayer, SwingConstants.CENTER);
turnLabel = new JLabel("Sıra: Bilinmiyor", SwingConstants.CENTER);

blackLabel.setFont(new Font("Arial", Font.BOLD, 16));
whiteLabel.setFont(new Font("Arial", Font.BOLD, 16));
turnLabel.setFont(new Font("Arial", Font.BOLD, 16));

topPanel.add(blackLabel);       
topPanel.add(turnLabel);
topPanel.add(whiteLabel);

add(topPanel, BorderLayout.NORTH);





        BoardPanel boardPanel = new BoardPanel();
        boardPanel.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                int x = (e.getX() - OFFSET + CELL_SIZE / 2) / CELL_SIZE;
                int y = (e.getY() - OFFSET + CELL_SIZE / 2) / CELL_SIZE;

                if (x >= 0 && x < SIZE && y >= 0 && y < SIZE) {
                    if (!game.isPlayerTurn(playerColor) || !game.isMyTurn()) {
                        JOptionPane.showMessageDialog(null, "Sıra sizde değil!");
                        return;
                    }

                    if (game.isValidMove(x, y, playerColor)) {
                        game.applyMove(x, y, playerColor);
                        game.setMyTurn(false); // Hamle yaptın, sıra rakipte!
                        updateTurnIndicator(false);
                        repaint();

                        try {
                            out.writeObject(new Message(
                                    MessageType.MOVE, "", x, y,
                                    currentPlayerName,
                                    (playerColor == 1 ? "BLACK" : "WHITE")
                            ));
                            out.flush();
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(null, "Hamle sunucuya gönderilemedi.");
                        }
                    } else {
                        JOptionPane.showMessageDialog(null, "Geçersiz hamle: " + game.getLastInvalidReason());
                    }
                }
            }
        });
        
        add(boardPanel, BorderLayout.CENTER);
        //turnLabel = new JLabel("Sıra: Bilinmiyor", SwingConstants.CENTER);
        turnLabel.setFont(new Font("Arial", Font.BOLD, 16));
        topPanel.add(turnLabel);
        // PAS GEÇ butonu altta
        btn_pass = new JButton("PAS GEÇ");
        btn_pass.setFont(new Font("Arial", Font.BOLD, 14));
        btn_pass.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent evt) {
                if (!game.isPlayerTurn(playerColor) || !game.isMyTurn()) {
                    JOptionPane.showMessageDialog(null, "Sıra sizde değil!");
                    return;
                }

                // 🟢 Önce kendi tarafında güncelle
                game.registerPass();
                game.switchTurn(); // kendi tarafında sıra değiştir
                game.setMyTurn(false); // Pas geçtin, sıra rakipte!
                updateTurnIndicator(false);
                updateBoard(); // GUI'yi yenile

                // 🟢 Sonra server'a pas mesajını gönder
                try {
                    out.writeObject(new Message(
                            MessageType.PASS, "", -1, -1,
                            currentPlayerName,
                            (playerColor == 1 ? "BLACK" : "WHITE")
                    ));
                    out.flush();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(null, "Pas mesajı gönderilemedi.");
                }
            }
        });

        btn_newgame = new JButton("YENİ OYUN BAŞLAT");
        btn_newgame.setFont(new Font("Arial", Font.BOLD, 14));
        btn_newgame.setBackground(new Color(200, 60, 60));
        btn_newgame.setForeground(Color.WHITE);

        btn_newgame.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent evt) {
                int result = JOptionPane.showConfirmDialog(
                        GameGUI.this,
                        "Oyunu kaybettiğinizi kabul ediyor musunuz?\nOyundan çıkış yapacaksınız.",
                        "Yeni Oyun Başlat",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );
                if (result == JOptionPane.YES_OPTION) {
                    // Bağlantıyı kapat
                    try {
                        if (out != null) {
                            out.close();
                        }
                        // Eğer Socket nesnesine erişimin varsa onu da kapatabilirsin:
                        // if (socket != null && !socket.isClosed()) socket.close();
                    } catch (Exception ex) {
                        // Hata olsa da devam et
                    }
                    // GUI'yi kapat
                    dispose();
                    // Artık sunucu handleDisconnect() ile rakibe mesaj gönderecek
                }
            }
        });

        // Butonları yan yana koyan panel
        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 20, 10));
        buttonPanel.setBackground(new Color(235, 200, 150)); // İsteğe bağlı

        buttonPanel.add(btn_pass);
        buttonPanel.add(btn_newgame);

// Eski: add(btn_pass, BorderLayout.SOUTH);
// Yeni:
        add(buttonPanel, BorderLayout.SOUTH);

        // Ekran boyutunu al
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        int screenWidth = screenSize.width;
        int screenHeight = screenSize.height;

// GUI penceresinin kendi boyutu
        int windowWidth = getWidth();
        int windowHeight = getHeight();

// Konum: Siyah solda, Beyaz sağda
        int x, y = 100;

        if (playerColor == 1) { // Siyah oyuncu
            x = (int) (screenWidth * 0.25) - windowWidth / 2;
        } else { // Beyaz oyuncu
            x = (int) (screenWidth * 0.60) - windowWidth / 2;
        }

        setLocation(x, y);

    }

    public void updateTurnIndicator(boolean isMyTurn) {
        if (isMyTurn) {
            turnLabel.setText("Sıra: SİZDE");
            turnLabel.setForeground(new Color(0, 128, 0));
        } else {
            turnLabel.setText("Sıra: Rakipte");
            turnLabel.setForeground(Color.RED);
        }
    }

    public void updateBoard() {
        repaint();
    }

    public void resetUI(String blackPlayer, String whitePlayer) {
        blackLabel.setText("Siyah: " + blackPlayer);
        whiteLabel.setText("Beyaz: " + whitePlayer);
        repaint();
    }

    private class BoardPanel extends JPanel {

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(new Color(235, 200, 150));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Color.BLACK);

            for (int i = 0; i < SIZE; i++) {
                g.drawLine(OFFSET, OFFSET + i * CELL_SIZE, OFFSET + (SIZE - 1) * CELL_SIZE, OFFSET + i * CELL_SIZE);
                g.drawLine(OFFSET + i * CELL_SIZE, OFFSET, OFFSET + i * CELL_SIZE, OFFSET + (SIZE - 1) * CELL_SIZE);
            }

            int[][] board = game.getBoard();
            for (int i = 0; i < SIZE; i++) {
                for (int j = 0; j < SIZE; j++) {
                    if (board[i][j] == 1) {
                        g.setColor(Color.BLACK);
                        g.fillOval(OFFSET + i * CELL_SIZE - 10, OFFSET + j * CELL_SIZE - 10, 20, 20);
                    } else if (board[i][j] == 2) {
                        g.setColor(Color.WHITE);
                        g.fillOval(OFFSET + i * CELL_SIZE - 10, OFFSET + j * CELL_SIZE - 10, 20, 20);
                    }
                }
            }
        }

        public Dimension getPreferredSize() {
            return new Dimension(SIZE * CELL_SIZE + 2 * OFFSET, SIZE * CELL_SIZE + 2 * OFFSET);
        }

    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 400, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 300, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    /**
     * @param args the command lineASDSAD
     */

    // Variables declaration - do not modify//GEN-BEGIN:variables
    // End of variables declaration//GEN-END:variables
}
