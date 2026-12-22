import java.awt.Color;
import java.awt.Toolkit;
import java.awt.Font;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * Compagnon PC PROJECT: EKLIPSE — les screameurs sur TOUS les écrans.
 *
 * Opt-in uniquement : le joueur lance ce programme lui-même, avec le
 * code d'appairage affiché en jeu (/eklipse compagnons oui).
 * Usage : java EklipseCompanion.java <ip-du-pc-minecraft> <code>
 * Exemple : java EklipseCompanion.java 192.168.1.42 123456
 *
 * Il interroge le serveur d'événements du mod (voir
 * docs/PROTOCOLE-COMPAGNONS.md) et affiche chaque événement en plein
 * écran sur chaque moniteur détecté, quelques secondes.
 */
public class EklipseCompanion {
	private static final List<JFrame> WINDOWS = new ArrayList<>();

	public static void main(String[] args) throws Exception {
		if (args.length < 2) {
			System.out.println("Usage : java EklipseCompanion.java <ip> <code-appairage> [port]");
			return;
		}
		String host = args[0];
		String code = args[1];
		int port = args.length > 2 ? Integer.parseInt(args[2]) : 8765;
		long since = 0;
		System.out.println("PROJECT: EKLIPSE compagnon PC — en écoute sur " + host + ":" + port);
		System.out.println("Écrans détectés : "
				+ GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices().length);
		while (true) {
			try {
				String body = fetch("http://" + host + ":" + port
						+ "/events?code=" + code + "&since=" + since);
				since = parseLong(body, "\"last\":", since);
				for (String event : splitEvents(body)) {
					String type = parseString(event, "\"type\":\"");
					String message = parseString(event, "\"message\":\"");
					if (message != null) {
						showOnAllScreens(type, message);
					}
				}
			} catch (Exception e) {
				System.out.println("Connexion perdue, nouvel essai dans 3 s...");
				Thread.sleep(3000);
			}
			Thread.sleep(700);
		}
	}

	private static String fetch(String url) throws Exception {
		HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
		conn.setConnectTimeout(3000);
		conn.setReadTimeout(3000);
		try (BufferedReader in = new BufferedReader(
				new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
			StringBuilder sb = new StringBuilder();
			String line;
			while ((line = in.readLine()) != null) {
				sb.append(line);
			}
			return sb.toString();
		}
	}

	private static List<String> splitEvents(String body) {
		List<String> events = new ArrayList<>();
		int i = 0;
		while ((i = body.indexOf("{\"index\":", i)) >= 0) {
			int end = body.indexOf('}', i);
			if (end < 0) {
				break;
			}
			events.add(body.substring(i, end + 1));
			i = end + 1;
		}
		return events;
	}

	private static String parseString(String json, String key) {
		int i = json.indexOf(key);
		if (i < 0) {
			return null;
		}
		int start = i + key.length();
		int end = json.indexOf('"', start);
		return end < 0 ? null : json.substring(start, end);
	}

	private static long parseLong(String json, String key, long fallback) {
		int i = json.indexOf(key);
		if (i < 0) {
			return fallback;
		}
		int start = i + key.length();
		int end = start;
		while (end < json.length() && Character.isDigit(json.charAt(end))) {
			end++;
		}
		try {
			return Long.parseLong(json.substring(start, end));
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	/** Plein écran sur chaque moniteur, fond noir, texte jaune. Fermeture auto.
	 *  Screamer : flash glitch bref + bip système, sur TOUS les écrans
	 *  (prompt d'origine : les effets aussi sur les autres moniteurs). */
	private static void showOnAllScreens(String type, String message) {
		SwingUtilities.invokeLater(() -> {
			hideAll();
			boolean screamer = "screamer".equals(type);
			if (screamer) {
				Toolkit.getDefaultToolkit().beep();
			}
			for (GraphicsDevice screen : GraphicsEnvironment
					.getLocalGraphicsEnvironment().getScreenDevices()) {
				Rectangle bounds = screen.getDefaultConfiguration().getBounds();
				JFrame frame = new JFrame("PROJECT: EKLIPSE");
				frame.setUndecorated(true);
				frame.setAlwaysOnTop(true);
				frame.setBounds(bounds);
				JLabel label = new JLabel(screamer ? "🐧 " + message : message,
						SwingConstants.CENTER);
				label.setFont(new Font(Font.MONOSPACED, Font.BOLD, screamer ? 72 : 40));
				label.setForeground(screamer ? Color.WHITE
						: "phase".equals(type) ? new Color(191, 217, 232)
						: new Color(232, 217, 138));
				label.setOpaque(true);
				label.setBackground(Color.BLACK);
				frame.add(label);
				frame.setVisible(true);
				WINDOWS.add(frame);
			}
			if (screamer) {
				// Flash glitch : inversion brève, 4 sursauts, puis noir.
				javax.swing.Timer flash = new javax.swing.Timer(110, null);
				int[] step = {0};
				flash.addActionListener(e -> {
					boolean invert = step[0]++ % 2 == 0;
					for (JFrame frame : WINDOWS) {
						JLabel label = (JLabel) frame.getContentPane().getComponent(0);
						label.setBackground(invert ? Color.WHITE : Color.BLACK);
						label.setForeground(invert ? Color.BLACK : Color.WHITE);
					}
					if (step[0] >= 6) {
						flash.stop();
					}
				});
				flash.start();
			}
			javax.swing.Timer timer = new javax.swing.Timer(screamer ? 2500 : 4000,
					e -> hideAll());
			timer.setRepeats(false);
			timer.start();
		});
	}

	private static void hideAll() {
		for (JFrame frame : WINDOWS) {
			frame.dispose();
		}
		WINDOWS.clear();
	}
}
