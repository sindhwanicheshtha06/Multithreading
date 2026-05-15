package Coding;

public class LayoverBooking {

	public boolean solution(double[] durations, double target_hours) {
		int n = durations.length;
		int cols = (int) (target_hours * 10);
		boolean[][] dp = new boolean[n + 1][cols + 1];
		for (int i = dp.length - 1; i >= 0; i--) {
			for (int j = 0; j < dp[i].length; j++) {
				if (i == dp.length - 1) {
					dp[i][j] = j == 0;
					continue;
				}
				dp[i][j] = dp[i + 1][j];
				if (j - (int) (durations[i] * 10) >= 0) {
					dp[i][j] = dp[i][j] || dp[i][j - (int) (durations[i] * 10)];
				}
			}
		}
		return dp[0][cols];
	}
	
	public int minimizeExactLayover(double[] durations, double X) {
        int rows = durations.length+1, cols = (int)(X*10);
        int[][] dp = new int[rows][cols+1];
        for(int i = dp.length-1;i>=0;i--)
        {
            for(int j=0;j<dp[i].length;j++)
            {
                System.out.println(i+" "+j);
                if(i == dp.length-1)
                {
                    if(j==0)
                    {
                        dp[i][j] = 0;
                    }
                    else{
                        dp[i][j] = Integer.MAX_VALUE;
                    }
                }
                else{
                    dp[i][j] = dp[i+1][j];
                    int nextTarget = (int)(durations[i]*10);
                    if(j>=nextTarget && dp[i][j-nextTarget]!=Integer.MAX_VALUE)
                    {
                        dp[i][j] = Math.min(dp[i][j],1+dp[i][j-nextTarget]);
                    }
                }
            }
        }
        return dp[0][cols] == Integer.MAX_VALUE ? 0 : dp[0][cols];
    }

}
