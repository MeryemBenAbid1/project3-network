/* =====================================================================
 *  VoiceRelay.java  -  push-to-talk voice over UDP (Seen Jeem server)
 * ---------------------------------------------------------------------
 *  (the same relay as our Brra Al-Salfa project)
 *  Players send small packets of microphone sound to the server, and the
 *  server sends each packet to every OTHER player. UDP is used because a
 *  late sound packet is useless: it is better to skip it than to wait.
 *
 *  packet = [type byte][name (writeUTF)][audio bytes]
 *    HELLO (1): "this address belongs to <name>"  (must be a real player)
 *    AUDIO (2): sound from the player at this address
 *    STOP  (3): the player let go of the talk button
 * ===================================================================== */

import java.io.*;
import java.net.*;
import java.util.*;

class VoiceRelay implements Runnable {
	static final byte HELLO = 1, AUDIO = 2, STOP = 3;

	private DatagramSocket socket;
	// which address belongs to which player
	private HashMap<SocketAddress, String> speakers = new HashMap<SocketAddress, String>();

	public void run() {
		try {
			socket = new DatagramSocket(QuizServer.VOICE_PORT);
			QuizServer.log("VOICE", "Voice relay started on UDP port " + QuizServer.VOICE_PORT + ".");
			byte[] buffer = new byte[4096];
			do {
				DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
				socket.receive(packet);
				handle(packet);
			} while (true);
		} catch (IOException ioEx) {
			QuizServer.log("VOICE", "Voice relay stopped: " + ioEx.getMessage());
		}
	}

	private void handle(DatagramPacket packet) {
		try {
			DataInputStream in =
			        new DataInputStream(new ByteArrayInputStream(packet.getData(), 0, packet.getLength()));
			byte type = in.readByte();
			String name = in.readUTF();
			SocketAddress from = packet.getSocketAddress();

			if (type == HELLO) {
				// only a connected player may register (no strangers on the line)
				if (QuizServer.isPlayerName(name)) {
					register(from, name);
				}
				return;
			}

			// AUDIO or STOP: use the REGISTERED name, not the one in the packet
			String speaker = nameOf(from);
			if (speaker == null) {
				return;
			}
			byte[] audio = new byte[in.available()];
			in.readFully(audio);

			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			DataOutputStream out = new DataOutputStream(bytes);
			out.writeByte(type);
			out.writeUTF(speaker);
			out.write(audio);
			byte[] data = bytes.toByteArray();

			// send it to everyone except the speaker
			ArrayList<SocketAddress> others = othersThan(from);
			for (int i = 0; i < others.size(); i++) {
				socket.send(new DatagramPacket(data, data.length, others.get(i)));
			}
		} catch (IOException ioEx) {
			// a broken packet: ignore it
		}
	}

	private synchronized void register(SocketAddress address, String name) {
		speakers.put(address, name);
	}

	private synchronized String nameOf(SocketAddress address) {
		return speakers.get(address);
	}

	private synchronized ArrayList<SocketAddress> othersThan(SocketAddress address) {
		ArrayList<SocketAddress> list = new ArrayList<SocketAddress>();
		for (SocketAddress a : speakers.keySet()) {
			if (!a.equals(address)) {
				list.add(a);
			}
		}
		return list;
	}

	// a player left: forget their address
	public synchronized void forget(String name) {
		speakers.values().removeAll(Collections.singleton(name));
	}
}
