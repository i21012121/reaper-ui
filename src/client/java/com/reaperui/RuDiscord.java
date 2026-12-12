package com.reaperui;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import net.minecraft.client.Minecraft;

/** DiscordRPC: talks to the Discord app on your computer directly. Needs your Discord Application ID in the config file. */
final class RuDiscord {
	private static volatile boolean running;
	private static volatile int generation;
	private static volatile Conn conn;
	private static Thread thread;

	private RuDiscord() {}

	private interface Conn {
		void write(byte[] data) throws IOException;

		byte[] readFrame() throws IOException;

		void close();
	}

	static void tick(Minecraft mc) {
		boolean want = RuConfig.on("discordrpc") && !RuConfig.discordId.isBlank();
		if (want && thread == null) {
			running = true;
			final int gen = ++generation;
			thread = new Thread(() -> run(gen), "ReaperUI-Discord");
			thread.setDaemon(true);
			thread.start();
		} else if (!want && thread != null) {
			running = false;
			generation++;
			Conn c = conn;
			if (c != null) c.close();
			thread = null;
		}
	}

	private static boolean alive(int gen) {
		return running && generation == gen;
	}

	private static void pause(int gen, int ms) {
		for (int waited = 0; waited < ms && alive(gen); waited += 500) {
			try {
				Thread.sleep(500);
			} catch (InterruptedException e) {
				return;
			}
		}
	}

	private static void run(int gen) {
		long start = System.currentTimeMillis() / 1000L;
		while (alive(gen)) {
			Conn c = null;
			try {
				c = open();
				if (c != null) {
					conn = c;
					c.write(frame(0, "{\"v\":1,\"client_id\":\"" + esc(RuConfig.discordId.trim()) + "\"}"));
					c.readFrame();
					while (alive(gen)) {
						c.write(frame(1, activity(start)));
						c.readFrame();
						pause(gen, 15000);
					}
				}
			} catch (Exception ignored) {
				// Discord closed or not running: try again later
			} finally {
				if (c != null) c.close();
				conn = null;
			}
			pause(gen, 8000);
		}
	}

	private static String activity(long start) {
		return "{\"cmd\":\"SET_ACTIVITY\",\"args\":{\"pid\":" + ProcessHandle.current().pid()
				+ ",\"activity\":{\"details\":\"Playing Minecraft 1.21.11\",\"state\":\"Reaper UI\",\"timestamps\":{\"start\":"
				+ start + "}}},\"nonce\":\"" + UUID.randomUUID() + "\"}";
	}

	private static String esc(String s) {
		return s.replace("\\", "\\\\").replace("\"", "\\\"");
	}

	private static byte[] frame(int opcode, String json) {
		byte[] body = json.getBytes(StandardCharsets.UTF_8);
		return ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN).putInt(opcode).putInt(body.length).put(body).array();
	}

	private static Conn open() {
		boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
		for (int i = 0; i < 10; i++) {
			try {
				if (windows) {
					return new WinConn(new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw"));
				}
				for (String base : new String[] {System.getenv("XDG_RUNTIME_DIR"), System.getenv("TMPDIR"), System.getenv("TMP"), System.getenv("TEMP"), "/tmp"}) {
					if (base == null || base.isEmpty()) continue;
					Path p = Path.of(base, "discord-ipc-" + i);
					if (Files.exists(p)) return new UnixConn(SocketChannel.open(UnixDomainSocketAddress.of(p)));
				}
			} catch (IOException | RuntimeException ignored) {
			}
		}
		return null;
	}

	private static final class WinConn implements Conn {
		private final RandomAccessFile file;

		WinConn(RandomAccessFile file) {
			this.file = file;
		}

		@Override
		public void write(byte[] data) throws IOException {
			file.write(data);
		}

		@Override
		public byte[] readFrame() throws IOException {
			byte[] head = new byte[8];
			file.readFully(head);
			int len = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN).getInt(4);
			if (len < 0 || len > 1_000_000) throw new IOException("bad frame");
			byte[] body = new byte[len];
			file.readFully(body);
			return body;
		}

		@Override
		public void close() {
			try {
				file.close();
			} catch (IOException ignored) {
			}
		}
	}

	private static final class UnixConn implements Conn {
		private final SocketChannel channel;

		UnixConn(SocketChannel channel) {
			this.channel = channel;
		}

		@Override
		public void write(byte[] data) throws IOException {
			ByteBuffer buf = ByteBuffer.wrap(data);
			while (buf.hasRemaining()) channel.write(buf);
		}

		private void readFully(byte[] out) throws IOException {
			ByteBuffer buf = ByteBuffer.wrap(out);
			while (buf.hasRemaining()) {
				if (channel.read(buf) < 0) throw new IOException("closed");
			}
		}

		@Override
		public byte[] readFrame() throws IOException {
			byte[] head = new byte[8];
			readFully(head);
			int len = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN).getInt(4);
			if (len < 0 || len > 1_000_000) throw new IOException("bad frame");
			byte[] body = new byte[len];
			readFully(body);
			return body;
		}

		@Override
		public void close() {
			try {
				channel.close();
			} catch (IOException ignored) {
			}
		}
	}
}
