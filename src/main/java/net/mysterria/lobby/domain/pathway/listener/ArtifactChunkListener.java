package net.mysterria.lobby.domain.pathway.listener;

import lombok.RequiredArgsConstructor;
import net.mysterria.lobby.domain.pathway.service.ArtifactService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;

@RequiredArgsConstructor
public class ArtifactChunkListener implements Listener {

    private final ArtifactService artifacts;

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        artifacts.onChunkLoad(event.getChunk());
    }
}
