// Source code is decompiled from a .class file using FernFlower decompiler.
package tcpclient;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;

public class TCPClient {
   private boolean shutdown;
   private Integer timeout;
   private Integer limit;

   public TCPClient(boolean var1, Integer var2, Integer var3) {
      this.shutdown = var1;
      this.timeout = var2;
      this.limit = var3;
   }

   public byte[] askServer(String var1, int var2, byte[] var3) throws IOException {
      Socket var4 = new Socket(var1, var2);
      if (this.timeout != null) {
         var4.setSoTimeout(this.timeout);
      }

      OutputStream var5 = var4.getOutputStream();
      if (var3 != null && var3.length > 0) {
         var5.write(var3);
         var5.flush();
      }

      if (this.shutdown) {
         var4.shutdownOutput();
      }

      InputStream var6 = var4.getInputStream();
      ByteArrayOutputStream var7 = new ByteArrayOutputStream();
      byte[] var8 = new byte[512];
      int var10 = 0;

      int var9;
      try {
         while((var9 = var6.read(var8)) != -1) {
            if (this.limit != null && var10 + var9 > this.limit) {
               var7.write(var8, 0, this.limit - var10);
               break;
            }

            var7.write(var8, 0, var9);
            var10 += var9;
         }
      } catch (SocketTimeoutException var12) {
      }

      var4.close();
      return var7.toByteArray();
   }
}
