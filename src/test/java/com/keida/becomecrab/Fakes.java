package com.keida.becomecrab;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/** Small stand-ins for game objects. Setters are remembered and getters give them back. */
final class Fakes
{
	private Fakes()
	{
	}

	/** Answers getX and isX from the map, and stores setX into it. Anything unknown gives 0, false or null. */
	@SuppressWarnings("unchecked")
	static <T> T of(Class<T> type, Map<String, Object> values)
	{
		return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (self, method, args) ->
		{
			String name = method.getName();
			if (name.equals("equals"))
			{
				return self == args[0];
			}
			if (name.equals("hashCode"))
			{
				return System.identityHashCode(self);
			}
			if (name.equals("toString"))
			{
				return type.getSimpleName() + values;
			}
			if (args != null && args.length == 1 && name.startsWith("set"))
			{
				values.put(name.substring(3), args[0]);
				return null;
			}
			values.merge("calls:" + name, 1, (a, b) -> (Integer) a + (Integer) b);
			Object value = values.get(name.startsWith("get") ? name.substring(3) : name);
			if (value != null)
			{
				return value;
			}
			Class<?> result = method.getReturnType();
			return result == boolean.class ? (Object) false : result == int.class ? (Object) 0 : null;
		});
	}

	static Map<String, Object> map(Object... pairs)
	{
		Map<String, Object> map = new HashMap<>();
		for (int i = 0; i < pairs.length; i += 2)
		{
			map.put((String) pairs[i], pairs[i + 1]);
		}
		return map;
	}
}
