// SPDX-License-Identifier: LGPL-3.0-or-later
package com.flt.carpetaddition.entrypoint;

import carpet.CarpetExtension;
import carpet.CarpetServer;
import net.fabricmc.api.ModInitializer;

public final class FltInitializer implements ModInitializer, CarpetExtension
{
	@Override
	public void onInitialize()
	{
		CarpetServer.manageExtension(this);
	}
}
