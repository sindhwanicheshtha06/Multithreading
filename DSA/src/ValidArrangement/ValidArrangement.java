package ValidArrangement;

import java.util.*;

public class ValidArrangement {

	public static List<Integer> generateValidArrangement(int n) {
		if (n == 1) {
			return List.of(1);
		}

		List<Integer> currArrangement = new ArrayList<>();
		int nextPowerOf2 = (int) Math.pow(2, 32 - Integer.numberOfLeadingZeros(n) - 1);
		if (n > nextPowerOf2) {
			nextPowerOf2 *= 2;
		}
		List<Integer> prevArrangement = generateValidArrangement(nextPowerOf2 / 2);
		int currElementsRemaining = n - prevArrangement.size();
		int idx = 0;
		int currNum = n;
		while (idx < prevArrangement.size()) {
			if (currElementsRemaining >= prevArrangement.size() - idx) {
				currArrangement.add(currNum);
				currNum--;
			}
			currArrangement.add(prevArrangement.get(idx));
			idx++;
		}
		return currArrangement;

	}

	public static void main(String[] args) {
		List<Integer> arrangement = generateValidArrangement(13);
		for (int value : arrangement) {
			System.out.print(value + " ");
		}
	}
}
