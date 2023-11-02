import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class InstantMessenger {

  private static List<String> userList = new ArrayList<>();
  public static void main(String[] args) {
    if (args.length != 3) {
      System.out.println("Invalid number of arguments.");
      System.out.println("Usage: java InstantMessenger <username> <serverURL> <mode>");
      return;
    }

    String username = args[0];
    String serverURL = args[1];
    String mode = args[2];

    if (!mode.equals("send") && !mode.equals("listen")) {
      System.out.println("Invalid mode. Use 'send' or 'listen'.");
      System.out.println("Usage: java InstantMessenger <username> <serverURL> <mode>");
      return;
    }

    // Check if the username is valid
    if (!isValidUsername(username)) {
      System.out.println("Invalid username. Username cannot include spaces, colons (:) or at signs (@).");
      System.out.println("Usage: java InstantMessenger <username> <serverURL> <mode>");
      return;
    }

    if (mode.equals("listen")) {
      sendRegistrationRequest(username, serverURL);
    } else {
      startSendMode(username, serverURL);
    }
  }

  // Send a registration request to the server
  private static void sendRegistrationRequest(String username, String serverURL) {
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

      String response = in.readLine();
      if (response != null && response.startsWith("HTTP/1.1 200 OK")) {
        System.out.println("Registration successful.");
      } else {
        System.out.println("Registration failed with response: " + response);
      }
    } catch (UnknownHostException e) {
      System.err.println("Host not found: " + serverURL);
    } catch (IOException e) {
      System.err.println("IO Error: " + e.getMessage());
    }
  }

  private static void startSendMode(String username, String serverURL) {
    try {
      System.out.println("Welcome, " + username + "!");
      Scanner scanner = new Scanner(System.in);

      while (true) {
        System.out.print("Enter a command (list/exit): ");
        String command = scanner.nextLine();

        if (command.equals("list")) {
          retrieveUserList(serverURL);
          printUserList();
        } else if (command.equals("exit")) {
          System.out.println("Goodbye!");
          break;
        } else {
          System.out.println("Unknown command. Please enter 'list' or 'exit'.");
        }
      }
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  // Retrieve and print the list of registered users
  private static void retrieveUserList(String serverURL) {
    try (Socket socket = new Socket(serverURL, 80);
         OutputStream out = socket.getOutputStream();
         BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

      String request = "GET /userlist.txt HTTP/1.1\r\n" +
        "Host: " + serverURL + "\r\n\r\n";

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
          System.out.println("Received line: " + line); // Add this line for debugging
          userList.add(line);
        }
        System.out.println("Finished while loop.");

      } else {
        System.out.println("User list retrieval failed with response: " + response);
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

  private static boolean isValidUsername(String username) {
    return !username.contains(" ") && !username.contains(":") && !username.contains("@");
  }

  // Implement your method to get the local IP address
  private static String getLocalIP() {
    // Replace with your implementation
    return "192.168.1.1";
  }

  // Implement your method to get the local port number
  public static String getLocalPort() {
    try {
      ServerSocket serverSocket = new ServerSocket(0);
      int port = serverSocket.getLocalPort();
      serverSocket.close();
      return Integer.toString(port);
    } catch (IOException e) {
      // Handle the exception or provide a default port
      return "12345"; // Default port if the assignment fails
    }
  }
}
