/* =====================================================================
 *  FindReply.java  -  "where is the server?" over UDP (Seen Jeem server)
 * ---------------------------------------------------------------------
 *  The FIND button of the player's sign-in sends a UDP BROADCAST
 *  (to 255.255.255.255, port 1205): every computer on the Wi-Fi gets it.
 *  This thread is the UDP server of Chapter 2 (like UDPEchoServer):
 *  it receives the datagram and answers "SEENJEEM:<tcp port>" to the
 *  address and port it came from. The player then knows our IP address,
 *  so nobody has to type it.
 * ===================================================================== */

import java.io.*;
import java.net.*;

class FindReply extends Thread {
	private DatagramSocket datagramSocket;
	private DatagramPacket inPacket, outPacket;
	private byte[] buffer;

	public void run() {
		try {
			datagramSocket = new DatagramSocket(QuizServer.FIND_PORT); // Step 1.
		} catch (SocketException sockEx) {
			QuizServer.log("ERROR", "Unable to attach to UDP port " + QuizServer.FIND_PORT + "!");
			return;
		}
		QuizServer.log("SERVER", "Players can find this server (UDP port " + QuizServer.FIND_PORT + ")");
		try {
			do {
				buffer = new byte[256]; // Step 2.
				inPacket = new DatagramPacket(buffer, buffer.length); // Step 3.
				datagramSocket.receive(inPacket); // Step 4.

				InetAddress clientAddress = inPacket.getAddress(); // Step 5.
				int clientPort = inPacket.getPort(); // Step 5.

				String messageIn = new String(inPacket.getData(), 0, inPacket.getLength()); // Step 6.
				if (messageIn.equals("SEENJEEM?")) {
					String messageOut = "SEENJEEM:" + QuizServer.PORT;
					outPacket = new DatagramPacket(
					        messageOut.getBytes(), messageOut.length(), clientAddress, clientPort); // Step 7.
					datagramSocket.send(outPacket); // Step 8.
					QuizServer.log("FIND", clientAddress.getHostAddress() + " is looking for us: answered");
				}
			} while (true);
		} catch (IOException ioEx) {
			ioEx.printStackTrace();
		} finally {
			datagramSocket.close(); // Step 9.
		}
	}
}
