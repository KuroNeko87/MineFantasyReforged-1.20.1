/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port) - verification harness (development only, never released)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.harness;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/** Result lines in the same vocabulary as the GameTests, written to the log and to the results file */
public final class HarnessLog {

	private static final Logger LOG = LoggerFactory.getLogger("MFR-Harness");
	private static PrintWriter out;

	private HarnessLog() {}

	static synchronized void open(String path)
	{
		if (path == null || path.isEmpty())
			return;
		try
		{
			out = new PrintWriter(new FileWriter(path, true));
		}
		catch (IOException e)
		{
			LOG.error("Cannot open harness results file {}", path, e);
		}
	}

	public static synchronized void line(String line)
	{
		LOG.info(line);
		if (out != null)
		{
			out.println(line);
			out.flush();
		}
	}

	public static void check(String id, List<String> problems, String summary)
	{
		if (problems.isEmpty())
			line("[mfr-net] PASS " + id + " (" + summary + ")");
		else
			for (String problem : problems)
				line("[mfr-net] FAIL " + id + ": " + problem);
	}

	/** An approved finding not fixed yet (R5): failing is expected, passing means the test should become required */
	public static void pending(String finding, List<String> problems)
	{
		if (problems.isEmpty())
			line("[mfr-net] R5-PENDING-PASSES " + finding + " (fixed: make this check required)");
		else
			for (String problem : problems)
				line("[mfr-net] R5-PENDING " + finding + ": " + problem);
	}

	public static void info(String text)
	{
		line("[mfr-net] INFO " + text);
	}
}
