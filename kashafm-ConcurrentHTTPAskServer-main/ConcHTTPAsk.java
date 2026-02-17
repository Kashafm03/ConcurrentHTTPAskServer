import java.net.*;
import java.io.*;
import tcpclient.TCPClient; 

public class ConcHTTPAsk {
    public static void main( String[] args) {
        // Your code here
        
               // Kontrollera att programmet startas med rätt antal argument
               if (args.length != 1) {
                System.err.println("Usage: java ConcHTTPAsk <port>");
                return;
            }
    
            int port = Integer.parseInt(args[0]); // Konverterar portnumret från sträng till integer
    
            try (ServerSocket serverSocket = new ServerSocket(port)) { // Skapar en server som lyssnar på den angivna porten
                System.out.println("ConcHTTPAsk Server is running on port " + port);
    
                while (true) { // Oändlig loop för att hantera inkommande klienter
                    try {
                        Socket clientSocket = serverSocket.accept(); // Väntar på en klientanslutning
                        new Thread(new ClientHandler(clientSocket)).start(); // Skapar en ny tråd för att hantera klienten
                    } catch (IOException e) {
                        System.err.println("Error accepting client connection: " + e.getMessage());
                    }
                }
            } catch (IOException e) {
                System.err.println("Could not start server: " + e.getMessage());
            }
        }
    }
    
    // En klass som hanterar klientförfrågningar i en separat tråd
    class ClientHandler implements Runnable {
        private final Socket clientSocket;
    
        public ClientHandler(Socket socket) {
            this.clientSocket = socket;
        }
    
        @Override
        public void run() {
            try {
                handleRequest(clientSocket); // Hanterar klientens förfrågan
            } catch (IOException e) {
                System.err.println("Error handling request: " + e.getMessage());
            } finally {
                try {
                    clientSocket.close(); // Stänger klientanslutningen när arbetet är klart
                } catch (IOException e) {
                    System.err.println("Error closing client socket: " + e.getMessage());
                }
            }
        }
    
        private void handleRequest(Socket clientSocket) throws IOException {
            BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream())); // Läser indata från klienten
            OutputStream out = clientSocket.getOutputStream(); // Förbereder utdataflödet till klienten
    
            // Läser den första raden i HTTP-förfrågan (t.ex. "GET /ask?hostname=example.com&port=1234 HTTP/1.1")
            String requestLine = reader.readLine();
            if (requestLine == null) {
                sendResponse(out, "400 Bad Request", "Invalid Request"); // Skickar felmeddelande om begäran är ogiltig
                return;
            }
    
            // Läser och ignorerar resterande HTTP-header-rader
            String line;
            while ((line = reader.readLine()) != null && !line.isEmpty()) {}
    
            // Kontrollerar att förfrågan är korrekt formaterad
            if (!requestLine.startsWith("GET /ask?") || !requestLine.endsWith("HTTP/1.1")) {
                sendResponse(out, "400 Bad Request", "Malformed HTTP Request");
                return;
            }
    
            // Extraherar parametrar från URL:en
            String[] queryParams = requestLine.split(" ")[1].substring(5).split("&");
            String hostname = null, string = "";
            Integer port = null, timeout = null, limit = null;
            boolean shutdown = false;
    
            for (String param : queryParams) {
                String[] keyValue = param.split("=");
                if (keyValue.length != 2) continue; // Hoppar över felaktiga parametrar
    
                try {
                    switch (keyValue[0]) {
                        case "hostname": hostname = keyValue[1]; break; // Hämtar värdet för hostname
                        case "port": port = Integer.parseInt(keyValue[1]); break; // Konverterar portnummer till int
                        case "string": string = keyValue[1] + "\n"; break; // Lägger till en ny rad i strängen
                        case "shutdown": shutdown = Boolean.parseBoolean(keyValue[1]); break; // Konverterar shutdown-värdet till boolean
                        case "limit": limit = Integer.parseInt(keyValue[1]); break; // Konverterar limit till int
                        case "timeout": timeout = Integer.parseInt(keyValue[1]); break; // Konverterar timeout till int
                    }
                } catch (NumberFormatException e) {
                    sendResponse(out, "400 Bad Request", "Invalid Parameter Value"); // Skickar felmeddelande om parametern är ogiltig
                    return;
                }
            }
    
            // Kontrollera att nödvändiga parametrar finns (hostname och port)
            if (hostname == null || port == null) {
                sendResponse(out, "400 Bad Request", "Missing Required Parameters");
                return;
            }
    
            // Använder TCPClient för att skicka en TCP-förfrågan till den angivna servern
            try {
                TCPClient tcpClient = new TCPClient(shutdown, timeout, limit);
                byte[] responseBytes = tcpClient.askServer(hostname, port, string.getBytes()); // Skickar data och får svar
                sendResponse(out, "200 OK", new String(responseBytes)); // Skickar tillbaka svaret till klienten
            } catch (IOException e) {
                sendResponse(out, "500 Internal Server Error", "TCP Connection Error"); // Skickar felmeddelande om TCP-anslutningen misslyckas
            }
        }
    
        // Metod för att skicka HTTP-svar till klienten
        private void sendResponse(OutputStream out, String status, String content) throws IOException {
            String response = "HTTP/1.1 " + status + "\r\n"
                            + "Content-Type: text/plain\r\n"
                            + "Content-Length: " + content.length() + "\r\n\r\n"
                            + content;
            out.write(response.getBytes()); // Skriver svaret till utströmmen
            out.flush(); // Säkerställer att allt skickas
    
    }
}

