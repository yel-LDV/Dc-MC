package com.botmaster.compatibility;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class ReflectionUtils {

    private static final String SERVER_VERSION;

    static {
        String packageName = Bukkit.getServer().getClass().getPackage().getName();
        SERVER_VERSION = packageName.substring(packageName.lastIndexOf('.') + 1);
    }

    private ReflectionUtils() {
    }

    public static String getServerVersion() {
        String name = Bukkit.getServer().getClass().getName();
        name = name.substring(23);
        return name;
    }

    public static Class<?> getNMSClass(String className) {
        try {
            String fullName = "net.minecraft.server." + SERVER_VERSION + "." + className;
            return Class.forName(fullName);
        } catch (ClassNotFoundException e) {
            try {
                String fullName = "net.minecraft.server." + className;
                return Class.forName(fullName);
            } catch (ClassNotFoundException ex) {
                throw new RuntimeException("NMS class not found: " + className, ex);
            }
        }
    }

    public static Class<?> getCraftBukkitClass(String className) {
        try {
            String fullName = "org.bukkit.craftbukkit." + SERVER_VERSION + "." + className;
            return Class.forName(fullName);
        } catch (ClassNotFoundException e) {
            try {
                String fullName = "org.bukkit.craftbukkit." + className;
                return Class.forName(fullName);
            } catch (ClassNotFoundException ex) {
                throw new RuntimeException("CraftBukkit class not found: " + className, ex);
            }
        }
    }

    public static Object getHandle(Object craftObject) {
        try {
            Method handleMethod = craftObject.getClass().getMethod("getHandle");
            handleMethod.setAccessible(true);
            return handleMethod.invoke(craftObject);
        } catch (Exception e) {
            throw new RuntimeException("Failed to get handle for: " + craftObject.getClass().getName(), e);
        }
    }

    public static void sendPacket(Player player, Object packet) {
        try {
            Object handle = getHandle(player);
            Field playerConnectionField = handle.getClass().getField("playerConnection");
            Object playerConnection = playerConnectionField.get(handle);
            Method sendPacketMethod = playerConnection.getClass().getMethod("sendPacket", getNMSClass("Packet"));
            sendPacketMethod.invoke(playerConnection, packet);
        } catch (Exception e) {
            throw new RuntimeException("Failed to send packet to player: " + player.getName(), e);
        }
    }

    public static Object createPacket(Class<?> packetClass, Object... args) {
        try {
            Class<?>[] paramTypes = new Class[args.length];
            for (int i = 0; i < args.length; i++) {
                paramTypes[i] = args[i].getClass();
            }
            Constructor<?> constructor = packetClass.getConstructor(paramTypes);
            constructor.setAccessible(true);
            return constructor.newInstance(args);
        } catch (Exception e) {
            try {
                Constructor<?> constructor = packetClass.getDeclaredConstructors()[0];
                constructor.setAccessible(true);
                return constructor.newInstance(args);
            } catch (Exception ex) {
                throw new RuntimeException("Failed to create packet: " + packetClass.getName(), ex);
            }
        }
    }

    public static void setField(Object target, String fieldName, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException("Failed to set field: " + fieldName, e);
        }
    }

    public static Object getField(Object target, String fieldName) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(target);
        } catch (Exception e) {
            throw new RuntimeException("Failed to get field: " + fieldName, e);
        }
    }

    public static Object getField(Object target, String fieldName, Class<?> clazz) {
        try {
            Field field = clazz.getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(target);
        } catch (Exception e) {
            return getField(target, fieldName);
        }
    }

    public static Method getMethod(Class<?> clazz, String methodName, Class<?>... paramTypes) {
        try {
            Method method = clazz.getDeclaredMethod(methodName, paramTypes);
            method.setAccessible(true);
            return method;
        } catch (Exception e) {
            throw new RuntimeException("Method not found: " + methodName + " in " + clazz.getName(), e);
        }
    }
}
