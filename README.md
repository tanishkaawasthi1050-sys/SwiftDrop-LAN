SwiftDrop

SwiftDrop is a desktop app for sharing files between computers on the same local network (LAN). No internet, cables or cloud uploads needed.


Features

Automatic device discovery: finds other computers running SwiftDrop on your network.

Fast file transfer: sends files directly over your local network.

Progress tracking: shows a live progress bar while files are sent and received.

Transfer history: keeps a record of past transfers.

Windows installer: easy setup with a standard installer.


Download

Get the latest installer from the Releases section of this page and run SwiftDrop-Setup.exe.

Windows Firewall may ask for permission the first time. Allow access on private networks so devices can find each other.


How to use

1. Install and open SwiftDrop on both computers.
2. Make sure both are connected to the same Wi-Fi or LAN.
3. Select the other device from the list.
4. Choose a file and click Send.


Build from source

Requirements: JDK and IntelliJ IDEA (or any Java IDE).

1. Clone the repository: https://github.com/tanishkaawasthi1050-sys/SwiftDrop-LAN.git
2. Open the project in IntelliJ IDEA.
3. Run Main.java.


Tech stack

Java, Swing for the user interface, Java sockets for networking, and Inno Setup for the Windows installer.


Project structure

Main.java: app entry point

MainWindow.java: main user interface

Discovery.java: finds devices on the network

FileTransfer.java: sends and receives files

Device.java: represents a discovered device

History.java and HistoryEntry.java: save transfer history

LogoMaker.java: generates the app logo
