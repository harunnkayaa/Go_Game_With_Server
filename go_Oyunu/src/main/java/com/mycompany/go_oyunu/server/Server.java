/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;

/**
 *
 * @author harnk
 */
public class Server {
public static void main(String[] args) {
        try {
            ServerSocket serverSocket = new ServerSocket(1234);
            System.out.println("Server başlatıldı...");

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Yeni bağlantı: " + clientSocket.getInetAddress());
                
                // Her client için yeni bir thread başlat
                SClient clientThread = new SClient(clientSocket);
                clientThread.start();
            }
        } catch (IOException e) {
            System.err.println("Server hatası: " + e.getMessage());
        }
    }
}
