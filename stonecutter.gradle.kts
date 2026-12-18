plugins {
    id("dev.kikugie.stonecutter")
    id("me.modmuss50.mod-publish-plugin") version "2.2.1" apply false
    id("net.neoforged.moddev") version "2.0.151" apply false
}

stonecutter active "26.3-fabric"

// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter parameters {
    swaps["mod_version"] = "\"${property("mod.version")}\";"
    swaps["minecraft"] = "\"${node.metadata.version}\";"
    constants["release"] = property("mod.id") != "template"
    // `//? if fabric` / `//? if neoforge`, from the project name (`26.3-fabric`)
    constants.match(node.metadata.project.substringAfterLast('-'), "fabric", "neoforge")

    replacements.string(eval(node.metadata.version, ">=26.2")) {
        replace("mc.screen", "mc.gui.screen()")
        replace("mc.setScreen(", "mc.gui.setScreen(")
        replace("Minecraft.getInstance().screen", "Minecraft.getInstance().gui.screen()")
        replace("Minecraft.getInstance().setScreen(", "Minecraft.getInstance().gui.setScreen(")
        replace("minecraft.screen", "minecraft.gui.screen()")
        replace("minecraft.setScreen(", "minecraft.gui.setScreen(")
        replace("client.screen", "client.gui.screen()")
        replace("client.setScreen(", "client.gui.setScreen(")
        // 26.2 split the HUD out of Gui: mc.gui is the screen manager, mc.gui.hud the HUD.
        replace("mc.gui.getChat()", "mc.gui.hud.getChat()")
    }

    replacements.string(eval(node.metadata.version, ">=26.4")) {
        replace("import net.minecraft.client.renderer.RenderPipelines;", "import net.minecraft.client.gui.GuiPipeline;")
        replace("RenderPipelines.GUI_TEXTURED", "GuiPipeline.TEXTURED")
        replace("isHoveredOrFocused()", "isHighlighted()")
        replace("GuiLayer", "HudLayer")
    }
}

val releaseVersions = listOf("26.1", "26.2", "26.3", "26.4").flatMap { listOf("$it-fabric", "$it-neoforge") }

stonecutter tasks {
    order("publishMods")
}

tasks.register("publishToAllPlatforms") {
    group       = "publishing"
    description = "Publish all release groups to Modrinth and CurseForge sequentially."
    dependsOn(releaseVersions.map { ":$it:publishMods" })
}

gradle.projectsEvaluated {
    releaseVersions.zipWithNext().forEach { (prev, next) ->
        val prevPublish = project(":$prev").tasks.matching { it.name == "publishMods" }
        project(":$next").tasks.matching { it.name.startsWith("publish") }.configureEach {
            mustRunAfter(prevPublish)
        }
    }
}
