package com.yiyu.app.ui.components

import com.yiyu.app.R
import com.yiyu.app.data.LocalTeamLogos


object LocalTeamLogoRes {
    private val byKey: Map<String, Int> = mapOf(
        "epl:ARS" to R.drawable.epl_ars,
        "epl:AVL" to R.drawable.epl_avl,
        "epl:BHA" to R.drawable.epl_bha,
        "epl:BOU" to R.drawable.epl_bou,
        "epl:BRE" to R.drawable.epl_bre,
        "epl:CHE" to R.drawable.epl_che,
        "epl:CRY" to R.drawable.epl_cry,
        "epl:EVE" to R.drawable.epl_eve,
        "epl:FUL" to R.drawable.epl_ful,
        "epl:IPS" to R.drawable.epl_ips,
        "epl:LEE" to R.drawable.epl_lee,
        "epl:LIV" to R.drawable.epl_liv,
        "epl:MCI" to R.drawable.epl_mci,
        "epl:MUN" to R.drawable.epl_mun,
        "epl:NEW" to R.drawable.epl_new,
        "epl:NFO" to R.drawable.epl_nfo,
        "epl:SUN" to R.drawable.epl_sun,
        "epl:TOT" to R.drawable.epl_tot,
        "nba:ATL" to R.drawable.nba_atl,
        "nba:BKN" to R.drawable.nba_bkn,
        "nba:BOS" to R.drawable.nba_bos,
        "nba:CHA" to R.drawable.nba_cha,
        "nba:CHI" to R.drawable.nba_chi,
        "nba:CLE" to R.drawable.nba_cle,
        "nba:DAL" to R.drawable.nba_dal,
        "nba:DEN" to R.drawable.nba_den,
        "nba:DET" to R.drawable.nba_det,
        "nba:GSW" to R.drawable.nba_gsw,
        "nba:HOU" to R.drawable.nba_hou,
        "nba:IND" to R.drawable.nba_ind,
        "nba:LAC" to R.drawable.nba_lac,
        "nba:LAL" to R.drawable.nba_lal,
        "nba:MEM" to R.drawable.nba_mem,
        "nba:MIA" to R.drawable.nba_mia,
        "nba:MIL" to R.drawable.nba_mil,
        "nba:MIN" to R.drawable.nba_min,
        "nba:NOP" to R.drawable.nba_nop,
        "nba:NYK" to R.drawable.nba_nyk,
        "nba:OKC" to R.drawable.nba_okc,
        "nba:ORL" to R.drawable.nba_orl,
        "nba:PHI" to R.drawable.nba_phi,
        "nba:PHX" to R.drawable.nba_phx,
        "nba:POR" to R.drawable.nba_por,
        "nba:SAC" to R.drawable.nba_sac,
        "nba:SAS" to R.drawable.nba_sas,
        "nba:TOR" to R.drawable.nba_tor,
        "nba:UTA" to R.drawable.nba_uta,
        "nba:WAS" to R.drawable.nba_was,
    )

    fun resForKey(key: String?): Int? = key?.let { byKey[it] }
}
