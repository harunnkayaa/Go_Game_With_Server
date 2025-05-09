/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package common;

/**
 *
 * @author harnk
 */
public enum MessageType {
   
    PLAYER_NAME,
    START,
    WAITING,
    RESTART_REQUEST,    // Yeni oyun başlatmak ister misiniz?
    RESTART_WAITING,    // Rakibin kararı bekleniyor
    MOVE,
    PASS,
    SURRENDER,
    GAME_END,
    ERROR,
    RESTART,
    TIMEOUT,
    SCORE_REQUEST,
    SCORE_REPORT, 
    ROOM_CREATED,    // Yeni oda oluşturulduğunda
    ROOM_CLOSED,     // Oda kapandığında
    PLAYER_WAITING,  // Oyuncu bekleme listesine eklendiğinde
    PLAYER_MATCHED,   // İki oyuncu eşleştiğinde
    GAME_END_WITH_RESTART,  
    
}


/*

// TODO add your handling code here:
        if (!game.isPlayerTurn(playerColor) || !game.isMyTurn()) {
            JOptionPane.showMessageDialog(null, "Sıra sizde değil!");
            return;
        }

        game.registerPass();
        game.switchTurn();
        game.setMyTurn(false);
        updateTurnIndicator(false);
        boardPanel.repaint();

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

*/