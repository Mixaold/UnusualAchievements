package dev.semisaint.unusualachievements.mixin;

//? if fabric && <=1.18.2 {
/*import dev.semisaint.unusualachievements.compat.PlatformEvents;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerChatMixin {
	@Shadow public ServerPlayer player;

	@Inject(method = "handleChat", at = @At("HEAD"))
	private void unusualachievements$onChat(ServerboundChatPacket packet, CallbackInfo ci) {
		String msg = packet.getMessage();
		if (msg != null && !msg.startsWith("/")) {
			ServerPlayer sender = this.player;
			if (sender != null && sender.getServer() != null) {
				sender.getServer().execute(() -> PlatformEvents.fireChatMessage(msg, sender));
			}
		}
	}
}
*///? }
