package tschipp.carryon.utils;

public class StringHelper
{
	public static boolean matchesWildcards(String str, String pattern)
	{
		for (String part : pattern.split("\\*"))
		{
			int index = str.indexOf(part);
			if (index == -1)
				return false;
			str = str.substring(index + part.length());
		}
		return true;
	}
}
