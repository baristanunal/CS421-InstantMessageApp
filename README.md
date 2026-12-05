# Peer-to-peer instant messenger

A command-line instant messenger in **Java**. Clients register with a small HTTP server that keeps the list of online users, then send messages straight to each other over **UDP** as unicast, multicast or broadcast.

Programming assignment for **CS 421 Computer Networks**, Bilkent University, Fall 2023. Individual work; the registry server (`BilkentMessageServer.java`) was provided by the course.

## How it works

1. A client starts in **listen** mode, picks a free UDP port and registers itself (`REGISTER user@IP:PORT`) with an HTTP `POST` to the server. The HTTP request is written by hand over a TCP socket.
2. A client in **send** mode fetches the user list with an HTTP `GET` and sends messages over UDP:
   - `unicast`: to one user
   - `multicast`: to a chosen group of users
   - `broadcast`: to everyone registered
3. Listeners print incoming messages as they arrive.

Input is validated (usernames cannot contain spaces, `:` or `@`) and network errors are handled.

## Running

```bash
cd src
javac BilkentMessageServer.java InstantMessenger.java
sudo java BilkentMessageServer                      # listens on port 80

java InstantMessenger alice localhost listen        # terminal 2
java InstantMessenger bob localhost send            # terminal 3: list / unicast / multicast / broadcast / exit
```
