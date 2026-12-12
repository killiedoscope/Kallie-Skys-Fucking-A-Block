"""Example guild-only Discord slash commands for the local KSFAB bridge."""

import asyncio
import json
import os

import discord
from discord import app_commands

from discord_bridge import send

GUILD = discord.Object(id=int(os.environ["KSFAB_DISCORD_GUILD_ID"]))
PORT = int(os.environ.get("KSFAB_DISCORD_BRIDGE_PORT", "27631"))


class BeepBoop(discord.Client):
    def __init__(self):
        super().__init__(intents=discord.Intents.none())
        self.tree = app_commands.CommandTree(self)

    async def setup_hook(self):
        for group in (server, employee, handbook):
            self.tree.add_command(group, guild=GUILD)
        await self.tree.sync(guild=GUILD)


server = app_commands.Group(name="server", description="KSFAB server")
employee = app_commands.Group(name="employee", description="KSFAB employee administration")
handbook = app_commands.Group(name="handbook", description="KSFAB Employee Handbook")


async def dispatch(interaction, action, target=None, tier=None):
    await interaction.response.defer(ephemeral=True, thinking=True)
    try:
        status, payload = await asyncio.to_thread(
            send, interaction.user.id, action, target, tier, port=PORT
        )
    except (OSError, ValueError, KeyError):
        await interaction.followup.send("The local KSFAB bridge is unavailable.", ephemeral=True)
        return
    message = json.dumps(payload, indent=2)
    await interaction.followup.send(
        f"KSFAB bridge returned {status}.\n```json\n{message}\n```",
        ephemeral=True,
        allowed_mentions=discord.AllowedMentions.none(),
    )


@server.command(name="status", description="Show the public player count and world difficulty")
async def server_status(interaction: discord.Interaction):
    await dispatch(interaction, "server.status")


@employee.command(name="inspect", description="Inspect an online employee by Minecraft UUID")
async def employee_inspect(interaction: discord.Interaction, uuid: str):
    await dispatch(interaction, "employee.inspect", uuid)


@employee.command(name="difficulty", description="Set or reset an online employee's personal difficulty")
@app_commands.choices(tier=[
    app_commands.Choice(name="I'm Too Young to Die", value="too_young_to_die"),
    app_commands.Choice(name="Hey, Not Too Rough", value="not_too_rough"),
    app_commands.Choice(name="Hurt Me Plenty", value="hurt_me_plenty"),
    app_commands.Choice(name="Ultra-Violence", value="ultra_violence"),
    app_commands.Choice(name="Nightmare!", value="nightmare"),
    app_commands.Choice(name="Reset", value="reset"),
])
async def employee_difficulty(interaction: discord.Interaction, uuid: str, tier: app_commands.Choice[str]):
    await dispatch(interaction, "employee.difficulty", uuid, tier.value)


@employee.command(name="incidents", description="View an online employee's latest recorded void incident")
async def employee_incidents(interaction: discord.Interaction, uuid: str):
    await dispatch(interaction, "employee.incidents", uuid)


@handbook.command(name="issue", description="Issue a replacement handbook to an online player")
async def handbook_issue(interaction: discord.Interaction, uuid: str):
    await dispatch(interaction, "handbook.issue", uuid)


if __name__ == "__main__":
    BeepBoop().run(os.environ["DISCORD_BOT_TOKEN"])
