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
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 *
 * @author harnk
 */
public class Client {
     private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private String playerName;
   
    
    public void connectToServer(String ip, int port, String playerName) {
    try {
        this.playerName = playerName;
        // CLIENT: Server'a localhost (127.0.0.1) IP'si ve 1234 portu üzerinden bağlanır
        socket = new Socket(ip, port); // AWS için IP değiştir, localhost serverına baplandı ama bu yanndaki ip değerinin anlamı nedir 
        out = new ObjectOutputStream(socket.getOutputStream());
        in = new ObjectInputStream(socket.getInputStream());

        // Sunucuya oyuncu adını gönder
        Message nameMsg = new Message(MessageType.PLAYER_NAME, playerName, -1, -1, playerName);
        out.writeObject(nameMsg);
        out.flush();
        
        // Oyun mantığı sınıfı oluştur
        GoGame game = new GoGame(playerName);

        // Dinleyici başlat
        CClient listener = new CClient(in, game, playerName, out);
listener.start();

       

    } catch (Exception e) {
        JOptionPane.showMessageDialog(null, "Bağlantı hatası: " + e.getMessage());
    }
}

}
