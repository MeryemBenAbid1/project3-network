/* =====================================================================
 *  Player.java  -  one player: name, group and look (kind.skin.hair.shirt.back.country).
 * ===================================================================== */

class Player {
	String name;
	int group = -1;
	String kind = "L"; //L long hair, S short hair, M/N/A our team
	String skin = "f3c9a3", hair = "3a2416", shirt = "-", back = "2b2763", country = "KW";

	Player(String name) {
		this.name = name;
	}

	String look() {
		return kind + "." + skin + "." + hair + "." + shirt + "." + back + "." + country;
	}

	void setLook(String look) {
		String[] p = look.split("\\.");
		if (p.length < 6)
			return;
		kind = p[0];
		skin = p[1];
		hair = p[2];
		shirt = p[3];
		back = p[4];
		country = p[5];
	}
}
