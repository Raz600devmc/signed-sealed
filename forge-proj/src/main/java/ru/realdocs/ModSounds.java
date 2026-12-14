package ru.realdocs;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
   public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "signedsealed");
   public static final RegistryObject<SoundEvent> PAPER = reg("paper");
   public static final RegistryObject<SoundEvent> PAGE = reg("page");
   public static final RegistryObject<SoundEvent> CARD = reg("card");
   public static final RegistryObject<SoundEvent> STAMP = reg("stamp");
   public static final RegistryObject<SoundEvent> PEN = reg("pen");
   public static final RegistryObject<SoundEvent> SHRED = reg("shred");
   public static final RegistryObject<SoundEvent> PRINT = reg("print");
   public static final RegistryObject<SoundEvent> CLICK = reg("click");
   public static final RegistryObject<SoundEvent> ALARM = reg("alarm");
   public static final RegistryObject<SoundEvent> SHUTTER = reg("shutter");
   public static final RegistryObject<SoundEvent> BARRIER = reg("barrier");
   public static final RegistryObject<SoundEvent> READER_OK = reg("reader_ok");
   public static final RegistryObject<SoundEvent> READER_DENY = reg("reader_deny");
   public static final RegistryObject<SoundEvent> TURNSTILE = reg("turnstile");
   public static final RegistryObject<SoundEvent> LOCKER = reg("locker");
   public static final RegistryObject<SoundEvent> DRONE_HUM = reg("drone_hum");
   public static final RegistryObject<SoundEvent> INTERCOM_ON = reg("intercom_on");
   public static final RegistryObject<SoundEvent> INTERCOM_OFF = reg("intercom_off");
   public static final RegistryObject<SoundEvent> INTERCOM_BELL = reg("intercom_bell");
   public static final RegistryObject<SoundEvent> CASH = reg("cash");
   public static final RegistryObject<SoundEvent> MUSIC_CHECKPOINT = reg("music.checkpoint_duty");

   private ModSounds() {
   }

   private static RegistryObject<SoundEvent> reg(String name) {
      return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("signedsealed", name)));
   }
}
