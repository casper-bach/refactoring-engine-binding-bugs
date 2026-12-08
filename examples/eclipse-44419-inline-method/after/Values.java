public class Values {
	protected long fValue1= System.currentTimeMillis() * 1 + 3;

	private long getValue(int i) {
		return System.currentTimeMillis() * i;
	}

	public static void main(String[] args) {
		// fValue1 should be about 4 times the current time
		System.out.println(Math.round((double) new Values().fValue1 / System.currentTimeMillis()));
	}
}
