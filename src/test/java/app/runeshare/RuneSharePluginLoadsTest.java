package app.runeshare;

import org.junit.Test;

public class RuneSharePluginLoadsTest
{
	@Test
	public void thePluginClassLoads() throws Exception
	{
		Class.forName("app.runeshare.RuneSharePlugin");
	}
}
