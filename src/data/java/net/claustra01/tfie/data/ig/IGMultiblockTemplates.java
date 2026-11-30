package net.claustra01.tfie.data.ig;

import com.google.common.hash.Hashing;
import net.claustra01.tfie.compat.ig.IGMultiblockTable;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public final class IGMultiblockTemplates implements DataProvider
{
    private final Map<ResourceLocation, ResourceLocation> replacements = IGMultiblockTable.replacements();
    private final Path outputFolder;

    public IGMultiblockTemplates(net.minecraft.data.PackOutput output)
    {
        this.outputFolder = output.getOutputFolder();
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output)
    {
        if(!ModList.get().isLoaded(net.claustra01.tfie.compat.ig.IGCatalog.MOD_ID))
            return CompletableFuture.completedFuture(null);

        Path directory = outputFolder.resolve("data/immersivegeology/structure/multiblocks");
        Set<String> written = new HashSet<>();
        Set<ResourceLocation> used = new HashSet<>();
        for(String name : net.claustra01.tfie.compat.ig.IGCatalog.MULTIBLOCK_TEMPLATES)
        {
            String source = "data/immersivegeology/structure/multiblocks/" + name + ".nbt";
            try(InputStream stream = IGMultiblockTemplates.class.getClassLoader().getResourceAsStream(source))
            {
                if(stream == null)
                    throw new IllegalStateException("The pinned IG distribution is missing " + source);
                CompoundTag template = NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap());
                ListTag palette = template.getList("palette", Tag.TAG_COMPOUND);
                boolean changed = false;
                for(int index = 0; index < palette.size(); index++)
                {
                    CompoundTag entry = palette.getCompound(index);
                    ResourceLocation original = ResourceLocation.tryParse(entry.getString("Name"));
                    ResourceLocation replacement = replacements.get(original);
                    if(replacement != null)
                    {
                        entry.putString("Name", replacement.toString());
                        used.add(replacement);
                        changed = true;
                    }
                }
                if(!changed)
                    continue;
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                NbtIo.writeCompressed(template, bytes);
                byte[] data = bytes.toByteArray();
                output.writeIfNeeded(directory.resolve(name + ".nbt"), data, Hashing.sha1().hashBytes(data));
                written.add(name + ".nbt");
            }
            catch(IOException exception)
            {
                throw new IllegalStateException("Unable to transform IG multiblock template " + name, exception);
            }
        }
        for(IGMultiblockTable.Replacement replacement : IGMultiblockTable.STORAGE_REPLACEMENTS)
            if(!used.contains(replacement.replacement()))
                throw new IllegalStateException("No IG template contains " + replacement.original());
        try(Stream<Path> files = Files.list(directory))
        {
            for(Path file : files.filter(path -> path.getFileName().toString().endsWith(".nbt"))
                    .filter(path -> !written.contains(path.getFileName().toString())).toList())
                Files.delete(file);
        }
        catch(IOException exception)
        {
            throw new IllegalStateException("Unable to remove unchanged IG multiblock overrides", exception);
        }
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public String getName()
    {
        return "TFIE Immersive Geology multiblock templates";
    }
}
