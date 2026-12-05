/* =====================================================================
 *  Sounds.java  -  short Mario-style sounds made in code (no sound files).
 *  EXTRA: a click on every button, and our own background tune played by
 *  Java's built-in MIDI synthesizer (the notes are written below, no file).
 * ===================================================================== */

import javax.sound.midi.*;
import javax.sound.sampled.*;

class Sounds {
	static final int COIN = 0, BUMP = 1, WRONG = 2, TURN = 3, CHAT = 4, CLICK = 5;
	static boolean on = true;

	private static final int[][][] NOTES = {{{988, 70}, {1319, 260}}, //COIN: B5 then E6
	        {{220, 40}, {175, 60}}, //BUMP: a block is hit
	        {{392, 120}, {330, 120}, {262, 240}}, //WRONG: going down
	        {{523, 80}, {659, 80}, {784, 140}}, //TURN: your turn / you answer
	        {{1568, 40}}, //CHAT: a short blip
	        {{2093, 14}}}; //CLICK: a tiny tick on every button

	private static final AudioFormat FORMAT = new AudioFormat(22050f, 8, 1, true, false);

	static void play(final int sound) {
		if (!on)
			return;
		new Thread() {
			public void run() {
				try {
					SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT);
					line.open(FORMAT);
					line.start();
					for (int[] note : NOTES[sound]) {
						byte[] wave = new byte[22050 * note[1] / 1000];
						int half = (int) (22050 / note[0] / 2);
						for (int i = 0; i < wave.length; i++)
							wave[i] = (byte) ((i / half) % 2 == 0 ? 18 : -18); //square wave, quiet
						line.write(wave, 0, wave.length);
					}
					line.drain();
					line.close();
				} catch (Exception ex) {
					//No speakers (or no sound system): play nothing
				}
			}
		}.start();
	}

	//---- EXTRA: the background music (MIDI) ----
	private static Sequencer sequencer;

	//Our own 4-bar tune: {note, length} (60 = middle C, length in 16th notes)
	private static final int[][] MELODY = {{72, 2}, {76, 2}, {79, 2}, {76, 2}, {81, 4}, {79, 4}, //bar 1
	        {77, 2}, {81, 2}, {84, 2}, {81, 2}, {79, 8}, //bar 2
	        {76, 2}, {79, 2}, {84, 2}, {79, 2}, {77, 2}, {76, 2}, {74, 4}, //bar 3
	        {72, 2}, {74, 2}, {76, 2}, {74, 2}, {72, 8}}; //bar 4
	private static final int[][] BASS = {{48, 8}, {45, 8}, {41, 8}, {48, 8}, {48, 8}, {43, 8}, {43, 8}, {48, 8}};

	//Starts (or stops) the music. It loops until it is stopped.
	static void music(boolean play) {
		try {
			if (!play) {
				if (sequencer != null)
					sequencer.stop();
				return;
			}
			if (sequencer == null) {
				Sequence song = new Sequence(Sequence.PPQ, 4); //4 ticks = 1 beat, so 1 tick = a 16th note
				Track track = song.createTrack();
				addPart(track, 0, 80, MELODY, 60); //channel 0: square lead
				addPart(track, 1, 38, BASS, 70); //channel 1: synth bass
				sequencer = MidiSystem.getSequencer();
				sequencer.open();
				sequencer.setSequence(song);
				sequencer.setTempoInBPM(132);
				sequencer.setLoopCount(Sequencer.LOOP_CONTINUOUSLY);
			}
			sequencer.setTickPosition(0);
			sequencer.start();
		} catch (Exception ex) {
			//No MIDI on this computer: the game works without music
		}
	}

	//One instrument on one channel: note on, wait, note off
	private static void addPart(Track track, int channel, int instrument, int[][] notes, int volume)
	        throws InvalidMidiDataException {
		track.add(new MidiEvent(new ShortMessage(ShortMessage.PROGRAM_CHANGE, channel, instrument, 0), 0));
		track.add(new MidiEvent(new ShortMessage(ShortMessage.CONTROL_CHANGE, channel, 7, volume), 0));
		long tick = 0;
		for (int[] n : notes) {
			track.add(new MidiEvent(new ShortMessage(ShortMessage.NOTE_ON, channel, n[0], 80), tick));
			track.add(new MidiEvent(new ShortMessage(ShortMessage.NOTE_OFF, channel, n[0], 0), tick + n[1] - 1));
			tick += n[1];
		}
	}
}
