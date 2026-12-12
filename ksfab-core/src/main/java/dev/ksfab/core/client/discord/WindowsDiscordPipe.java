package dev.ksfab.core.client.discord;

import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinBase;
import com.sun.jna.platform.win32.WinNT;
import com.sun.jna.ptr.IntByReference;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.ByteChannel;

final class WindowsDiscordPipe implements ByteChannel {
    private static final int PIPE_NOWAIT = 1;
    private static final int ERROR_NO_DATA = 232;
    private static final int ERROR_PIPE_BUSY = 231;
    private static final int ERROR_BROKEN_PIPE = 109;
    private final WinNT.HANDLE handle;
    private boolean open = true;

    private WindowsDiscordPipe(WinNT.HANDLE handle) {
        this.handle = handle;
    }

    static WindowsDiscordPipe connect() throws IOException {
        var api = Kernel32.INSTANCE;
        for (int i = 0; i < 10; i++) {
            var handle = api.CreateFile("\\\\?\\pipe\\discord-ipc-" + i, WinNT.GENERIC_READ | WinNT.GENERIC_WRITE,
                    0, null, WinNT.OPEN_EXISTING, 0, null);
            if (!WinBase.INVALID_HANDLE_VALUE.equals(handle)) {
                if (api.SetNamedPipeHandleState(handle, new IntByReference(PIPE_NOWAIT), null, null)) {
                    return new WindowsDiscordPipe(handle);
                }
                api.CloseHandle(handle);
            }
        }
        throw new IOException("Discord desktop named pipe unavailable");
    }

    @Override public int read(ByteBuffer target) throws IOException {
        byte[] bytes = new byte[Math.min(target.remaining(), 4096)];
        var count = new IntByReference();
        var api = Kernel32.INSTANCE;
        if (!api.ReadFile(handle, bytes, bytes.length, count, null)) {
            int error = api.GetLastError();
            if (error == ERROR_NO_DATA) return 0;
            if (error == ERROR_BROKEN_PIPE) return -1;
            throw new IOException("Discord named pipe read failed (" + error + ")");
        }
        target.put(bytes, 0, count.getValue());
        return count.getValue();
    }

    @Override public int write(ByteBuffer source) throws IOException {
        byte[] bytes = new byte[Math.min(source.remaining(), 4096)];
        source.duplicate().get(bytes);
        var count = new IntByReference();
        var api = Kernel32.INSTANCE;
        if (!api.WriteFile(handle, bytes, bytes.length, count, null)) {
            int error = api.GetLastError();
            if (error == ERROR_NO_DATA || error == ERROR_PIPE_BUSY) return 0;
            throw new IOException("Discord named pipe write failed (" + error + ")");
        }
        source.position(source.position() + count.getValue());
        return count.getValue();
    }

    @Override public boolean isOpen() { return open; }
    @Override public void close() {
        if (open) {
            open = false;
            Kernel32.INSTANCE.CloseHandle(handle);
        }
    }
}
