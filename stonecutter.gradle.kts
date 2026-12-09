plugins {
    id("dev.kikugie.stonecutter")
    id("me.modmuss50.mod-publish-plugin") version "2.2.1" apply false
}

stonecutter active "26.3"

// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter parameters {
    swaps["mod_version"] = "\"${property("mod.version")}\";"
    swaps["minecraft"] = "\"${node.metadata.version}\";"
    constants["release"] = property("mod.id") != "template"
    dependencies["fapi"] = node.project.property("deps.fabric_api") as String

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
}

val releaseVersions = listOf("26.1", "26.2", "26.3")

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
        project(":$next").tasks.matching { it.name == "publishMods" }.configureEach {
            mustRunAfter(project(":$prev").tasks.matching { it.name == "publishMods" })
        }
    }
}
