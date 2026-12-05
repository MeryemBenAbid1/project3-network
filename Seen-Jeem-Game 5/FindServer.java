/* =====================================================================
 *  FindServer.java  -  the FIND button: a UDP broadcast "where is the server?"
 * ===================================================================== */

import java.io.*;
import java.net.*;

class FindServer {
	static final int FIND_PORT = 1205;

	static String find() {
		DatagramSocket datagramSocket = null;
		try {
			datagramSocket = new DatagramSocket(); //Step 1.
			datagramSocket.setBroadcast(true);
			datagramSocket.setSoTimeout(2000); //wait at most 2 s
			String message = "SEENJEEM?";
			DatagramPacket outPacket = new DatagramPacket(message.getBytes(), message.length(),
			        InetAddress.getByName("255.255.255.255"), FIND_PORT); //Step 2.
			datagramSocket.send(outPacket); //Step 3.
			//Also ask this laptop itself (a broadcast does not always come back to us)
			datagramSocket.send(new DatagramPacket(
			        message.getBytes(), message.length(), InetAddress.getByName("127.0.0.1"), FIND_PORT));

			byte[] buffer = new byte[256]; //Step 4.
			DatagramPacket inPacket = new DatagramPacket(buffer, buffer.length); //Step 5.
			datagramSocket.receive(inPacket); //Step 6.
			String response = new String(inPacket.getData(), 0, inPacket.getLength()); //Step 7.
			if (!response.startsWith("SEENJEEM:"))
				return null;
			String address = inPacket.getAddress().getHostAddress();
			return address.equals("127.0.0.1") ? "" : address; //"" = this laptop
		} catch (IOException ioEx) {
			return null; //timeout: nobody answered
		} finally {
			if (datagramSocket != null)
				datagramSocket.close(); //Step 8.
		}
	}
}
