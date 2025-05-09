/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package common;

import java.io.Serializable;

/**
 *
 * @author harnk
 */
public class Message implements  Serializable {
     private static final long serialVersionUID = 1L;

    private MessageType type;
    private String content;  // oyuncu adı, kazanan vs.
    private int x;
    private int y;
    private String senderId;
    private String playerColor; // eklendi: BLACK veya WHITE
    private boolean isYourTurn; // YENİ: Sıra sende mi?
    

    public Message(MessageType type, String content, int x, int y, String senderId,String playerColor,boolean isYourTurn) {
        this.type = type;
        this.content = content;
        this.x = x;
        this.y = y;
        this.senderId = senderId;
        this.playerColor = playerColor;
                this.isYourTurn = isYourTurn;
    }
    
    // Alternatif constructor: color olmadan da kullanılabilir
public Message(MessageType type, String content, int x, int y, String senderId) {
    this(type, content, x, y, senderId, null,false);    
}

// Eski constructor: color ile, isYourTurn olmadan
    public Message(MessageType type, String content, int x, int y, String senderId, String playerColor) {
        this(type, content, x, y, senderId, playerColor, false);
    }
    // Getter'lar
    public MessageType getType() { return type; }
    public String getContent() { return content; }
    public int getX() { return x; }
    public int getY() { return y; }
    public String getSenderId() { return senderId; }
    public String getPlayerColor() { return playerColor; }
    public boolean isYourTurn() { return isYourTurn; }

    // Setter'lar (opsiyonel)
    public void setType(MessageType type) { this.type = type; }
    public void setContent(String content) { this.content = content; }
    public void setX(int x) { this.x = x; }
    public void setY(int y) { this.y = y; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public void setPlayerColor(String playerColor) { this.playerColor = playerColor; }
    public void setYourTurn(boolean isYourTurn) { this.isYourTurn = isYourTurn; }
}
