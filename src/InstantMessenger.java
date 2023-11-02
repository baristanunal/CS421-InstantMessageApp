import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class InstantMessenger {

  private static List<String> userList = new ArrayList<>();
  private static int userPortNumber;

  public static void main(String[] args) {
    if (args.length != 3) {
      System.out.println("Invalid number of arguments.");
      System.out.println("Usage: java InstantMessenger <username> <serverURL> <mode>\n");
      return;
    }

    String username = args[0];
    String serverURL = args[1];
    String mode = args[2];

    if (!mode.equals("send") && !mode.equals("listen")) {
      System.out.println("Invalid mode. Use 'send' or 'listen'.");
      System.out.println("Usage: java InstantMessenger <username> <serverURL> <mode>\n");
      return;
    }

    // Check if the username is valid
    if (!isValidUsername(username)) {
      System.out.println("Invalid username. Username cannot include spaces, colons (:) or at signs (@).");
      System.out.println("Usage: java InstantMessenger <username> <serverURL> <mode>\n");
      return;
    }

    if (mode.equals("listen")) {
      startListenMode(username, serverURL);
    } else {
      startSendMode(username, serverURL);
    }
  }

  private static void startSendMode(String username, String serverURL) {
    try {
      // Check whether a user with <username> exists in the server
      retrieveUserList(serverURL);
      for (String user : userList) {
        String recipientUsername = user.split("@")[0];
        if (recipientUsername.equals(username)) {
          System.out.println("Error: The username '" + username + "' already exists in the server.");
          return;
        }
      }

      System.out.println("Welcome, " + username + "!");
      Scanner scanner = new Scanner(System.in);

      while (true) {
        System.out.print("Enter a command (list/unicast/broadcast/multicast/exit): ");
        String command = scanner.nextLine();

        if (command.equals("list")) {
          printUserList();
        }
        else if (command.startsWith("unicast")) {
          retrieveUserList(serverURL);
          unicastMessage(username, command);
        }
        else if (command.startsWith("broadcast")) {
          retrieveUserList(serverURL);
          broadcastMessage(username, command);
        }
        else if (command.startsWith("multicast")) {
          retrieveUserList(serverURL);
          multicastMessage(username, command);
        }
        else if (command.equals("exit")) {
          System.out.println("Goodbye!\n");
          break;
        }
        else {
          System.out.println("Unknown command. Please enter 'list', 'unicast', 'broadcast', 'multicast' or 'exit'.\n");
        }
      }
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  private static void startListenMode(String username, String serverURL) {
    try {
      // Register the user
      String response = sendRegistrationRequest(username, serverURL);

      if (response != null && response.startsWith("HTTP/1.1 200 OK")) {
        System.out.println("Registration successful.");
        System.out.println("Welcome, " + username + "!\n");
      } else {
        System.out.println("Registration failed with response: " + response + "\n");
        return;
      }

      // Enter an infinite loop to listen to incoming messages
      try (DatagramSocket socket = new DatagramSocket(userPortNumber)) {
        while (true) {
          listenForMessages(socket);
        }
      } catch (Exception e) {
        e.printStackTrace();
      }
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  private static void listenForMessages(DatagramSocket socket) throws IOException {

    byte[] buffer = new byte[1024];

    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
    socket.receive(packet);

    String message = new String(packet.getData(), 0, packet.getLength());

    // Print the received message in the format <username>: <message>
    System.out.println(message);

  }

  // Send a registration request to the server
  private static String sendRegistrationRequest(String username, String serverURL) {
    try (Socket socket = new Socket(serverURL, 80);
         OutputStream out = socket.getOutputStream();
         BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

      String registrationData = "REGISTER " + username + "@" + getLocalIP() + ":" + getLocalPort();
      String request = "POST /userlist.txt HTTP/1.1\r\n" +
        "Host: " + serverURL + "\r\n" +
        "Content-Length: " + registrationData.length() + "\r\n\r\n" +
        registrationData;

      out.write(request.getBytes());
      out.flush();

      // Return the response
      return in.readLine();

    } catch (UnknownHostException e) {
      System.err.println("Host not found: " + serverURL + "\n");
    } catch (IOException e) {
      System.err.println("IO Error: " + e.getMessage());
    }
    return "Error: Exception occurred.";
  }

  // Retrieve and print the list of registered users
  private static void retrieveUserList(String serverURL) {
    try (Socket socket = new Socket(serverURL, 80);
         OutputStream out = socket.getOutputStream();
         BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

      String request = "GET /userlist.txt HTTP/1.1\r\n" +
        "Host: " + serverURL + "\r\n" +
        "Connection: close\r\n\r\n";

      out.write(request.getBytes());
      out.flush();

      String response = in.readLine();
      if (response != null && response.startsWith("HTTP/1.1 200 OK")) {
        userList.clear();
        String line;

        while ((line = in.readLine()) != null) {  // ignore the headers
          if (line.isEmpty()) {
            // This is an empty line, indicating the end of headers
            break;
          }
        }

        while ((line = in.readLine()) != null) {  // process the user list
          userList.add(line);
        }

      } else {
        System.out.println("User list retrieval failed with response: " + response + "\n");
      }
    } catch (UnknownHostException e) {
      System.err.println("Host not found: " + serverURL);
    } catch (IOException e) {
      System.err.println("IO Error: " + e.getMessage());
    }
  }

  private static void printUserList() {
    System.out.println("The online users are:");
    for (String user : userList) {
      // Extract the username part before "@"
      String[] parts = user.split("@");
      if (parts.length >= 1) {
        System.out.println(parts[0]);
      }
    }
  }

  private static void unicastMessage(String senderUsername, String command) {
    // Parse the unicast command to extract the recipient username and message
    String[] parts = command.split(" ");
    if (parts.length >= 3) {
      String recipientUsername = parts[1];
      String message = command.substring(command.indexOf('"') + 1, command.lastIndexOf('"'));

      // Send the message using UDP
      sendUDPMessage(senderUsername, recipientUsername, message);

    } else {
      System.out.println("Invalid unicast command format. Use 'unicast <username> \"<message>\"'.");
    }
  }

  private static void broadcastMessage(String senderUsername, String command) {
    // Check if the command starts with "broadcast" and contains the expected format
    if (!isValidBroadcastCommand(command)) {
      System.out.println("Invalid broadcast command format. Usage: broadcast “<message>”");
      return;
    }

    String message = command.substring(command.indexOf('"') + 1, command.lastIndexOf('"'));

    for (String user : userList) {
      String recipientUsername = user.split("@")[0];
      if (!recipientUsername.equals(senderUsername)) {
        sendUDPMessage(senderUsername, recipientUsername, message);
      }
    }
  }

  private static void multicastMessage(String senderUsername, String command) {
    // Check if the command starts with "multicast" and contains the expected format
    if (!isValidMulticastCommand(command)) {
      System.out.println("Invalid multicast command format. Usage: multicast [<username1>, <username2>, …, <usernameN>] “<message>”");
      return;
    }

    String message = command.substring(command.indexOf('"') + 1, command.lastIndexOf('"'));
    String recipientsPart = command.substring(command.indexOf('[') + 1, command.lastIndexOf(']'));

    String[] recipients = recipientsPart.split(",");

    for (String recipient : recipients) {
      recipient = recipient.trim();
      if (!recipient.isEmpty()) {
        sendUDPMessage(senderUsername, recipient, message);
      }
    }
  }

  private static void sendUDPMessage(String senderUsername, String recipientUsername, String message) {
    try (DatagramSocket socket = new DatagramSocket()) {
      // Find the recipient entry in the user list and extract address and port
      String recipientAddress = null;
      int recipientPort = 0;

      for (String user : userList) {
        if (user.startsWith(recipientUsername + "@")) {
          // Parse the recipient entry to get address and port
          String[] parts = user.split("@");
          if (parts.length >= 2) {
            String[] addressPort = parts[1].split(":");
            if (addressPort.length >= 2) {
              recipientAddress = addressPort[0];
              recipientPort = Integer.parseInt(addressPort[1]);
              break;
            }
          }
        }
      }

      if (recipientAddress != null && recipientPort != 0) {
        // Prepare the message data
        String fullMessage = senderUsername + ": " + message;
        byte[] data = fullMessage.getBytes();
        InetAddress address = InetAddress.getLocalHost();

        // Create a UDP packet and send it
        try {
          DatagramPacket packet = new DatagramPacket(data, data.length, address, recipientPort);
          socket.send(packet);
          System.out.println("Message sent to " + recipientUsername);
        } catch(IllegalArgumentException e) {
          System.err.println("Illegal Argument: " + e.getMessage());
        }
      } else {
        System.out.println("User " + recipientUsername + " is not found");
      }
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  private static boolean isValidUsername(String username) {
    return !username.contains(" ") && !username.contains(":") && !username.contains("@");
  }

  // Function to check if the command has the expected broadcast format
  private static boolean isValidBroadcastCommand(String command) {
    return command.matches("^broadcast [“\"].*[”\"]$");
  }

  // Function to check if the command has the expected multicast format
  private static boolean isValidMulticastCommand(String command) {
    return command.matches("^multicast \\[.*\\] \".*\"$");
  }

  // This can be changed to any local IP address.
  private static String getLocalIP() {
    return "192.168.1.1";
  }

  public static String getLocalPort() {
    try {
      ServerSocket serverSocket = new ServerSocket(0);
      userPortNumber = serverSocket.getLocalPort();
      serverSocket.close();
      return Integer.toString(userPortNumber);
    } catch (IOException e) {
      // Handle the exception or provide a default port
      return "12345"; // Default port if the assignment fails
    }
  }
}
