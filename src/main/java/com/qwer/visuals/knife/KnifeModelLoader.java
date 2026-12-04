package com.qwer.visuals.knife;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;

/**
 * Fabric ModelLoadingPlugin. Сами модели (bayonet/m9_bayonet/butterfly/karambit)
 * и их скины подтягиваются ванильным загрузчиком через items definition,
 * а плагин следит за тем, какие нож-модели реально запеклись после перезагрузки ресурсов.
 *
 * Если в твоей версии Fabric API у контекста AfterBakeItem нет itemId() —
 * замени вызов на ту форму, что есть (id предмета / верхнеуровневый id).
 */
public final class KnifeModelLoader implements ModelLoadingPlugin {
    private static boolean registered;

    private KnifeModelLoader() {}

    public static void init() {
        if (registered) return;
        registered = true;
        ModelLoadingPlugin.register(new KnifeModelLoader());
    }

    @Override
    public void onInitializeModelLoader(Context pluginContext) {
        KnifeModels.clearBaked();
        pluginContext.modifyItemModelAfterBake().register((model, context) -> {
            if (KnifeModels.isKnifeId(context.itemId())) {
                KnifeModels.markBaked(context.itemId());
            }
            return model;
        });
    }
}
